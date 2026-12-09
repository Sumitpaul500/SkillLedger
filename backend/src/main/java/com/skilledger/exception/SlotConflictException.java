package com.skilledger.exception;

public class SlotConflictException extends RuntimeException {
    private final String mentorId;
    private final String startTime;
    private final String endTime;

    public SlotConflictException(String message) {
        super(message);
        this.mentorId = null;
        this.startTime = null;
        this.endTime = null;
    }

    public SlotConflictException(String message, String mentorId, String startTime, String endTime) {
        super(message);
        this.mentorId = mentorId;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getMentorId() {
        return mentorId;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }
}
