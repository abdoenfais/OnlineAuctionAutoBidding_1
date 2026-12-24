package com.auction.model;

public enum BidMode {
    MANUAL("يدوية"),
    AUTO("آلية");

    private final String arabicLabel;

    BidMode(String arabicLabel) {
        this.arabicLabel = arabicLabel;
    }

    public String getArabicLabel() {
        return arabicLabel;
    }
}
