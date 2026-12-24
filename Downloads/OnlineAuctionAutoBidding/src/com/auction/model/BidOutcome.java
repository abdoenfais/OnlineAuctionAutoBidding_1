package com.auction.model;

import java.math.BigDecimal;

/** Result of a submitted bid: whether the caller leads afterwards, and at what price. */
public final class BidOutcome {
    private final boolean leading;
    private final String leaderId;
    private final BigDecimal currentPrice;

    public BidOutcome(boolean leading, String leaderId, BigDecimal currentPrice) {
        this.leading = leading;
        this.leaderId = leaderId;
        this.currentPrice = currentPrice;
    }

    public boolean leading() { return leading; }
    public String leaderId() { return leaderId; }
    public BigDecimal currentPrice() { return currentPrice; }
}
