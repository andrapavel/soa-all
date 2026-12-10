package ro.ubb.soa.apavel.notification;

/**
 * @param type     event type, used as the SSE event name
 * @param username owner of the event (null = broadcast to everybody)
 * @param data     raw JSON payload forwarded to the browser
 */
public record Notification(String type, String username, String data) {
}
