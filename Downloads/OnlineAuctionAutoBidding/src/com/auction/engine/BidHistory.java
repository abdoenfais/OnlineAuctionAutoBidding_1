package com.auction.engine;

import com.auction.model.AuctionItem;
import com.auction.model.Bid;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Generic bid-history store: each auction has a chronological Deque of bids. */
public final class BidHistory<T extends AuctionItem> {
    private final Map<String, Deque<Bid>> historyByAuction = new LinkedHashMap<>();

    public synchronized void add(T item, Bid bid) {
        if (!item.getId().equals(bid.getAuctionId())) {
            throw new IllegalArgumentException("سجل المزايدة لا يخص المزاد " + item.getId());
        }
        historyByAuction.computeIfAbsent(item.getId(), key -> new ArrayDeque<>()).addLast(bid);
    }

    /** Returns an unmodifiable copy, oldest first. */
    public synchronized List<Bid> getHistory(String auctionId) {
        Deque<Bid> history = historyByAuction.get(auctionId);
        return history == null ? List.of() : List.copyOf(history);
    }
}
