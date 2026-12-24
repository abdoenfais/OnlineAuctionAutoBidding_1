package com.auction.engine;

import com.auction.model.AuctionItem;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.function.Predicate;

/** Ready-made, composable filtering rules. A new rule is one new method returning a lambda. */
public final class AuctionFilters {
    private AuctionFilters() { }

    public static Predicate<AuctionItem> open() {
        return AuctionItem::isOpen;
    }

    public static Predicate<AuctionItem> endingWithin(Duration window, LocalDateTime now) {
        LocalDateTime limit = now.plus(window);
        return open().and(item -> !item.getEndAt().isAfter(limit));
    }

    public static Predicate<AuctionItem> hasBids() {
        return item -> item.getHighestBidderId() != null;
    }

    public static Predicate<AuctionItem> priceAtMost(BigDecimal limit) {
        return item -> item.getCurrentPrice().compareTo(limit) <= 0;
    }
}
