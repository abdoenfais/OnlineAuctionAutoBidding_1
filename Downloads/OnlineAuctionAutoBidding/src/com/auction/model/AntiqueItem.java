package com.auction.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.math.RoundingMode;

public final class AntiqueItem extends AuctionItem {
    private static final BigDecimal FIVE_PERCENT = new BigDecimal("0.05");
    private static final BigDecimal MIN_INCREMENT = new BigDecimal("10.00");

    public AntiqueItem(String id, String title, String description,
                       BigDecimal openingPrice, LocalDateTime endAt) {
        super(id, title, description, openingPrice, endAt);
    }

    @Override public String getCategoryLabel() { return "تحفة فنية"; }

    @Override
    public BigDecimal minimumIncrement(BigDecimal currentPrice) {
        return currentPrice.multiply(FIVE_PERCENT).max(MIN_INCREMENT).setScale(2, RoundingMode.HALF_UP);
    }

    @Override public BigDecimal commissionRate() { return new BigDecimal("0.0500"); }
    @Override public BigDecimal insuranceRate() { return new BigDecimal("0.0250"); }
    @Override public String insuranceTerms() { return "تأمين خاص بالمقتنيات النادرة بنسبة 2.5% من سعر البيع النهائي."; }
}
