package inboxia.producer;

public class OutboxDeliveryException extends RuntimeException {
    public OutboxDeliveryException(String message, Exception e) {
        super(message, e);
    }

    public OutboxDeliveryException(String message) {
        super(message);
    }
}