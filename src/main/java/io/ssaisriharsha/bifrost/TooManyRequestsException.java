package io.ssaisriharsha.bifrost;

public class TooManyRequestsException extends Exception {
    public TooManyRequestsException() {
        super(BifrostConstants.Messages.TOO_MANY_REQUESTS);
    }
}
