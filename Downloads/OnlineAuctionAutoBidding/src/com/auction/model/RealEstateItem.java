package com.auction.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class RealEstateItem extends AuctionItem {
    private static final BigDecimal ONE_PERCENT = new BigDecimal("0.01");
    private static final BigDecimal MIN_INCREMENT = new BigDecimal("100.00");

    public RealEstateItem(String id, String title, String description,
                          BigDecimal openingPrice, LocalDateTime endAt) {
        super(id, title, description, openingPrice, endAt);
    }

    @Override public String getCategoryLabel() { return "عقار"; }

    @Override
    public BigDecimal minimumIncrement(BigDecimal currentPrice) {
        BigDecimal percentage = currentPrice.multiply(ONE_PERCENT);
        return percentage.max(MIN_INCREMENT).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Override public BigDecimal commissionRate() { return new BigDecimal("0.0200"); }
    @Override public BigDecimal insuranceRate() { return new BigDecimal("0.0150"); }
    @Override public String insuranceTerms() { return "تأمين تقديري بنسبة 1.5% من سعر البيع النهائي."; }
}
