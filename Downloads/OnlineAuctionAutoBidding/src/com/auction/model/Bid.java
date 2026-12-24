package com.auction.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class Bid {
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final String auctionId;
    private final String bidderId;
    private final String bidderName;
    private final BigDecimal amount;
    private final BidMode mode;
    private final LocalDateTime createdAt;

    public Bid(String auctionId, String bidderId, String bidderName,
               BigDecimal amount, BidMode mode, LocalDateTime createdAt) {
        this.auctionId = Objects.requireNonNull(auctionId);
        this.bidderId = Objects.requireNonNull(bidderId);
        this.bidderName = Objects.requireNonNull(bidderName);
        this.amount = Objects.requireNonNull(amount);
        this.mode = Objects.requireNonNull(mode);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public String getAuctionId() { return auctionId; }
    public String getBidderId() { return bidderId; }
    public String getBidderName() { return bidderName; }
    public BigDecimal getAmount() { return amount; }
    public BidMode getMode() { return mode; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return createdAt.format(DISPLAY_FORMAT) + " | " + bidderName + " (" + bidderId + ") | "
                + amount.toPlainString() + " | " + mode.getArabicLabel();
    }
}
