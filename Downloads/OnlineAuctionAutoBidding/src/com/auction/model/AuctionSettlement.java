package com.auction.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class AuctionSettlement {
    private final String auctionId;
    private final String itemTitle;
    private final String winnerId;
    private final String winnerName;
    private final BigDecimal finalPrice;
    private final BigDecimal commission;
    private final BigDecimal insurance;
    private final BigDecimal buyerTotal;
    private final BigDecimal sellerNet;

    public AuctionSettlement(String auctionId, String itemTitle, String winnerId, String winnerName,
                             BigDecimal finalPrice, BigDecimal commission, BigDecimal insurance,
                             BigDecimal buyerTotal, BigDecimal sellerNet) {
        this.auctionId = Objects.requireNonNull(auctionId);
        this.itemTitle = Objects.requireNonNull(itemTitle);
        this.winnerId = winnerId;
        this.winnerName = winnerName;
        this.finalPrice = Objects.requireNonNull(finalPrice);
        this.commission = Objects.requireNonNull(commission);
        this.insurance = Objects.requireNonNull(insurance);
        this.buyerTotal = Objects.requireNonNull(buyerTotal);
        this.sellerNet = Objects.requireNonNull(sellerNet);
    }

    /** Settlement of an auction that closed without any bid. */
    public static AuctionSettlement unsold(String auctionId, String itemTitle) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        return new AuctionSettlement(auctionId, itemTitle, null, null, zero, zero, zero, zero, zero);
    }

    public boolean hasWinner() { return winnerId != null; }
    public String getAuctionId() { return auctionId; }
    public String getItemTitle() { return itemTitle; }
    public String getWinnerId() { return winnerId; }
    public String getWinnerName() { return winnerName; }
    public BigDecimal getFinalPrice() { return finalPrice; }
    public BigDecimal getCommission() { return commission; }
    public BigDecimal getInsurance() { return insurance; }
    public BigDecimal getBuyerTotal() { return buyerTotal; }
    public BigDecimal getSellerNet() { return sellerNet; }
}
