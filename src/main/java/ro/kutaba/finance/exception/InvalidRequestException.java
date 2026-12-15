package ro.kutaba.finance.exception;

/** A request the client can fix itself: answered with 400 Bad Request and this message. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
