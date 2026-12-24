package com.auction.model;

import java.math.BigDecimal;

/** Read-only view of a wallet, safe to hand to the UI and reports. */
public final class WalletSnapshot {
    private final BigDecimal balance;
    private final BigDecimal reserved;
    private final BigDecimal available;

    public WalletSnapshot(BigDecimal balance, BigDecimal reserved, BigDecimal available) {
        this.balance = balance;
        this.reserved = reserved;
        this.available = available;
    }

    public BigDecimal balance() { return balance; }
    public BigDecimal reserved() { return reserved; }
    public BigDecimal available() { return available; }
}
