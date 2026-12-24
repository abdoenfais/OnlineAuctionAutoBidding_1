package com.auction.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.math.RoundingMode;

public final class ElectronicsItem extends AuctionItem {
    private static final BigDecimal TWO_PERCENT = new BigDecimal("0.02");
    private static final BigDecimal MIN_INCREMENT = new BigDecimal("5.00");

    public ElectronicsItem(String id, String title, String description,
                           BigDecimal openingPrice, LocalDateTime endAt) {
        super(id, title, description, openingPrice, endAt);
    }

    @Override public String getCategoryLabel() { return "أجهزة إلكترونية"; }

    @Override
    public BigDecimal minimumIncrement(BigDecimal currentPrice) {
        return currentPrice.multiply(TWO_PERCENT).max(MIN_INCREMENT).setScale(2, RoundingMode.HALF_UP);
    }

    @Override public BigDecimal commissionRate() { return new BigDecimal("0.0300"); }
    @Override public BigDecimal insuranceRate() { return new BigDecimal("0.0100"); }
    @Override public String insuranceTerms() { return "تأمين ضد أضرار النقل بنسبة 1% من سعر البيع النهائي."; }
}
