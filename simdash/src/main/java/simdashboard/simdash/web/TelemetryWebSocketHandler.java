package simdashboard.simdash.web;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Труба на страницу: помнит подключённые браузеры и рассылает им кадры в виде JSON.
 *
 * Сообщения бывают двух видов:
 *   {"state":"WAITING"}                         - заезда нет, страница показывает ожидание
 *   {"state":"RACING","speedKmh":121,...}     - заезд идёт, дальше все поля кадра
 */
@Component
public class TelemetryWebSocketHandler extends TextWebSocketHandler {

    // Все страницы, которые сейчас подключены (потокобезопасный набор)
    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    public void broadcastWaiting() {
        send("{\"state\":\"WAITING\"}");
    }

    public void broadcast(Record frame) {
        send(toJson("RACING", frame));
    }

    private void send(String json) {
        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    synchronized (session) {
                        session.sendMessage(message);
                    }
                }
            } catch (IOException e) {
                sessions.remove(session);
            }
        }
    }


    private static String toJson(String state, Record frame) {
        StringBuilder json = new StringBuilder("{\"build\":\"mobile6\",\"state\":\"").append(state).append('"');
        for (RecordComponent component : frame.getClass().getRecordComponents()) {
            try {
                Object value = component.getAccessor().invoke(frame);
                json.append(",\"").append(component.getName()).append("\":").append(jsonValue(value));
            } catch (ReflectiveOperationException e) {

            }
        }
        return json.append('}').toString();
    }

    private static String jsonValue(Object value) {
        if (value == null) return "null";
        if (value instanceof Double d && (d.isNaN() || d.isInfinite())) return "null";
        if (value instanceof Float f && (f.isNaN() || f.isInfinite())) return "null";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        return "\"" + String.valueOf(value).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
