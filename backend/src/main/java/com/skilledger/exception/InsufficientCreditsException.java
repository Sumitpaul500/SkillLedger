package com.skilledger.exception;

public class InsufficientCreditsException extends RuntimeException {
    private final int available;
    private final int requested;

    public InsufficientCreditsException(String message) {
        super(message);
        this.available = 0;
        this.requested = 0;
    }

    public InsufficientCreditsException(int available, int requested) {
        super(String.format("Insufficient credits: available=%d, required=%d", available, requested));
        this.available = available;
        this.requested = requested;
    }

    public int getAvailable() {
        return available;
    }

    public int getRequested() {
        return requested;
    }
}
