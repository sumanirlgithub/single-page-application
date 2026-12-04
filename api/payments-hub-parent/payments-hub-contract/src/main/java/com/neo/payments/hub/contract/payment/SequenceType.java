package com.neo.payments.hub.contract.payment;

public enum SequenceType {

    FRST,   // First collection in a series
    RCUR,   // Recurring collection
    OOFF,   // One-off collection
    FNAL    // Final collection in a series
}