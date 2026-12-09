package com.skilledger.exception;

public class DuplicateSettlementException extends RuntimeException {
    private final String transactionId;

    public DuplicateSettlementException(String transactionId) {
        super(String.format("Settlement transaction '%s' has already been recorded and processed.", transactionId));
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
