const video = document.getElementById("waiting-video");
const connection = document.getElementById("connection");


let socket = null;
let retryTimer = null;
let lastMessage = 0;
let previousState = null;



document.addEventListener("visibilitychange", handleVisibility);

window.addEventListener("pagehide", suspend);
window.addEventListener("pageshow", connect);
window.addEventListener("online", connect);

setInterval(checkConnection, 2000);


connect();


function connect()
{
    if (document.hidden || socket !== null)
    {
        return;
    }

    clearTimeout(retryTimer);

    let protocol = "ws://";

    if (window.location.protocol === "https:")
    {
        protocol = "wss://";
    }

    const address = protocol + window.location.host + "/ws/telemetry";

    lastMessage = Date.now();

    socket = new WebSocket(address);

    socket.onmessage = receiveMessage;
    socket.onclose = reconnect;
}


function receiveMessage(event)
{
    const data = JSON.parse(event.data);

    lastMessage = Date.now();

    connection.hidden = true;

    render(data);
}


function render(data)
{
    let empty = 0;

    if (data.state === "RACING")
    {
        empty = "—";
    }

    updateVideo(data.state);

    showValue("tc-value", data.tc, empty);
    showValue("map-value", data.map, empty);
    showValue("tcc-value", data.tcc, empty);
    showValue("aps-value", data.aps, empty);
    showValue("s12-value", data.s12, empty);
    showValue("abs-value", data.abs, empty);

    showValue("rpm-value", data.rpm, empty);

    let gear = data.gear;

    if (data.state !== "RACING")
    {
        gear = 0;
    }
    else if (gear === 0)
    {
        gear = "N";
    }
    else if (gear === -1)
    {
        gear = "R";
    }

    showValue("gear-value", gear, empty);

    let speed = empty;

    if (Number.isFinite(data.speedKmh) &&
        data.speedKmh >= 0 &&
        data.speedKmh <= 600)
    {
        speed = Math.round(data.speedKmh);
    }

    showValue("speed-value", speed, empty);

    showValue("laptime-value", formatLapTime(data.lapTime), empty);
    showValue("diff-value", formatDelta(data.diff), empty);

    showValue("tgear-value", formatNumber(data.tgear, 0), empty);
    showValue("toil-value", formatNumber(data.toil, 0), empty);
    showValue("tmot-value", formatNumber(data.tmot, 0), empty);

    showValue("fuel-lap-value", formatNumber(data.fuelLap, 2), empty);
    showValue("fuel-used-value", formatNumber(data.fuelUsed, 2), empty);
}


function showValue(id, value, empty)
{
    if (value === null || value === undefined)
    {
        value = empty;
    }

    document.getElementById(id).textContent = value;
}


function formatNumber(value, decimals)
{
    if (!Number.isFinite(value))
    {
        return null;
    }

    return value.toFixed(decimals);
}


function formatLapTime(ms)
{
    if (!Number.isFinite(ms) || ms < 0)
    {
        return null;
    }

    const minutes = Math.floor(ms / 60000);
    const seconds = Math.floor(ms / 1000) % 60;
    const millis = Math.floor(ms % 1000);

    const secondsText = String(seconds).padStart(2, "0");
    const millisText = String(millis).padStart(3, "0");

    return minutes + ":" + secondsText + "." + millisText;
}


function formatDelta(ms)
{
    if (!Number.isFinite(ms))
    {
        return null;
    }

    let sign = "+";

    if (ms < 0)
    {
        sign = "-";
    }

    const seconds = Math.abs(ms) / 1000;

    return sign + seconds.toFixed(3);
}


function updateVideo(state)
{
    if (state === previousState)
    {
        return;
    }

    previousState = state;

    if (state === "RACING")
    {
        video.style.display = "none";
        video.pause();
    }
    else
    {
        video.style.display = "block";
        video.play().catch(videoError);
    }
}


function videoError(error)
{
    console.warn("Error with video", error);
}


function disconnect()
{
    clearTimeout(retryTimer);

    if (socket !== null)
    {
        socket.onclose = null;
        socket.onmessage = null;

        socket.close();

        socket = null;
    }
}

function reconnect()
{
    disconnect();

    if (document.hidden)
    {
        return;
    }

    render({state: "WAITING"});

    connection.textContent = "Reconnect";
    connection.hidden = false;

    retryTimer = setTimeout(connect, 1200);
}


function checkConnection()
{
    const silence = Date.now() - lastMessage;

    if (socket !== null && silence > 8000)
    {
        reconnect();
    }
}


function handleVisibility()
{
    if (document.hidden)
    {
        suspend();
    }
    else
    {
        connect();
    }
}


function suspend()
{
    disconnect();

    video.pause();

    previousState = null;

    connection.textContent = "Connect";
    connection.hidden = false;

    video.style.display = "block";
}