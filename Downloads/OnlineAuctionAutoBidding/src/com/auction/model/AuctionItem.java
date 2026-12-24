package com.auction.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;

/** Base entity for all auction categories. */
public abstract class AuctionItem implements Identifiable {
    private final String id;
    private final String title;
    private final String description;
    private final BigDecimal openingPrice;
    private final LocalDateTime endAt;
    private BigDecimal currentPrice;
    private String highestBidderId;
    private AuctionStatus status;

    protected AuctionItem(String id, String title, String description,
                          BigDecimal openingPrice, LocalDateTime endAt) {
        this.id = requireText(id, "معرّف المزاد");
        this.title = requireText(title, "عنوان السلعة");
        this.description = description == null ? "" : description.trim();
        this.openingPrice = Money.requirePositive(openingPrice, "السعر الافتتاحي");
        this.endAt = Objects.requireNonNull(endAt, "موعد انتهاء المزاد مطلوب");
        this.currentPrice = this.openingPrice;
        this.status = AuctionStatus.OPEN;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " لا يجوز أن يكون فارغاً.");
        }
        return value.trim();
    }

    public abstract String getCategoryLabel();
    public abstract BigDecimal minimumIncrement(BigDecimal currentPrice);
    public abstract BigDecimal commissionRate();
    public abstract BigDecimal insuranceRate();
    public abstract String insuranceTerms();

    public final BigDecimal minimumNextBid() {
        return currentPrice.add(minimumIncrement(currentPrice)).setScale(2, RoundingMode.HALF_UP);
    }

    public final BigDecimal calculateCommission(BigDecimal salePrice) {
        return salePrice.multiply(commissionRate()).setScale(2, RoundingMode.HALF_UP);
    }

    public final BigDecimal calculateInsurance(BigDecimal bidAmount) {
        return bidAmount.multiply(insuranceRate()).setScale(2, RoundingMode.HALF_UP);
    }

    public final BigDecimal buyerTotal(BigDecimal bidAmount) {
        return bidAmount.add(calculateInsurance(bidAmount)).setScale(2, RoundingMode.HALF_UP);
    }

    /** Called only by the auction engine after all business checks succeed. */
    public final void recordLeadingBid(BigDecimal amount, String bidderId) {
        Objects.requireNonNull(amount, "قيمة المزايدة مطلوبة");
        if (status != AuctionStatus.OPEN) {
            throw new IllegalStateException("لا يمكن تسجيل مزايدة في مزاد مغلق.");
        }
        if (amount.compareTo(currentPrice) <= 0) {
            throw new IllegalArgumentException("يجب أن تكون المزايدة أعلى من السعر الحالي.");
        }
        currentPrice = amount.setScale(2, RoundingMode.HALF_UP);
        highestBidderId = requireText(bidderId, "معرّف المزايد");
    }

    public final void close() {
        status = AuctionStatus.CLOSED;
    }

    @Override public final String getId() { return id; }
    public final String getTitle() { return title; }
    public final String getDescription() { return description; }
    public final BigDecimal getOpeningPrice() { return openingPrice; }
    public final LocalDateTime getEndAt() { return endAt; }
    public final BigDecimal getCurrentPrice() { return currentPrice; }
    public final String getHighestBidderId() { return highestBidderId; }
    public final AuctionStatus getStatus() { return status; }
    public final boolean isOpen() { return status == AuctionStatus.OPEN; }

    @Override
    public String toString() {
        return id + " | " + title + " | " + getCategoryLabel()
                + " | السعر الحالي: " + currentPrice.toPlainString()
                + " | الحالة: " + status;
    }
}
