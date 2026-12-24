package com.auction.exception;

/** Unchecked business exception: the auction is no longer accepting bids. */
public class AuctionEndedException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public AuctionEndedException(String message) { super(message); }
}
