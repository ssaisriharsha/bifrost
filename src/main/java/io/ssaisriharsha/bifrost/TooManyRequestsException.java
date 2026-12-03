package io.ssaisriharsha.bifrost;

public class TooManyRequestsException extends Exception {
    public TooManyRequestsException() {
        super("Max request limit exceeded.");
    }
}
