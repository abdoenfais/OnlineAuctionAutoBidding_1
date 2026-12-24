package com.auction.model;

import java.math.BigDecimal;

/** Immutable bidder profile. The live wallet is owned privately by the auction engine. */
public final class Bidder implements Identifiable {
    private final String id;
    private final String displayName;
    private final BigDecimal openingBalance;

    public Bidder(String id, String displayName, BigDecimal openingBalance) {
        if (id == null || id.trim().isEmpty() || displayName == null || displayName.trim().isEmpty()) {
            throw new IllegalArgumentException("معرّف المزايد واسمه مطلوبان.");
        }
        this.id = id.trim();
        this.displayName = displayName.trim();
        this.openingBalance = Money.requireNonNegative(openingBalance, "رصيد البداية");
    }

    @Override public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
}
