package com.auction.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Matches the constructor of every concrete item, so constructor references can be registered. */
@FunctionalInterface
public interface ItemFactory {
    AuctionItem create(String id, String title, String description,
                       BigDecimal openingPrice, LocalDateTime endAt);
}
