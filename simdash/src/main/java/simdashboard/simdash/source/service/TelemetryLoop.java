package simdashboard.simdash.source.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import simdashboard.simdash.model.TelemetryDashBoard;
import simdashboard.simdash.web.TelemetryWebSocketHandler;

import java.util.List;

@Component
public class TelemetryLoop {

    private static final int interval_ms = 2500;
    private Status status = Status.Waiting;

    private final List<GameSource> games;
    private GameSource actvGame = null;
    private long lastGameCheck = 0;

    private TelemetryWebSocketHandler webHandler;



    public TelemetryLoop(List<GameSource> games, TelemetryWebSocketHandler webHandler)
    {
        this.games = games;
        this.webHandler = webHandler;
    }


    @Scheduled(fixedRate = 33)
    public void tick()
    {
        if (status == Status.Waiting)
        {
            waitForRace();
        }
        else
        {
            readFrame();
        }
    }

    private void waitForRace()
    {
        long now = System.currentTimeMillis();
        if (now - lastGameCheck < interval_ms)
        {
            return;
        }
        lastGameCheck = now;
        webHandler.broadcastWaiting();

        for (GameSource game : games)
        {
            if (game.isAvailable() && game.isInRace())
            {
                actvGame = game;
                status = Status.InRace;
                System.out.println("ЗАЕЗД: " + game.getClass().getSimpleName());
                return;
            }
            game.disconnect();
        }
    }

    private void readFrame()
    {
        try
        {
            if (!actvGame.isInRace())
            {
                backToWaiting("ОЖИДАНИЕ");
                return;
            }
            TelemetryDashBoard frame = actvGame.record();
            webHandler.broadcast(frame);
        }
        catch (RuntimeException e)
        {
            backToWaiting("ОЖИДАНИЕ (ошибка: " + e.getMessage() + ")");
        }
    }

    private void backToWaiting(String message)
    {
        if(actvGame != null)
        {
            actvGame.disconnect();
        }

        actvGame = null;
        status = Status.Waiting;
        webHandler.broadcastWaiting();

        System.out.println(message);
    }



}
