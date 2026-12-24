package com.auction.exception;

/** Checked business exception: the bid breaks a bidding rule. */
public class InvalidBidException extends Exception {
    private static final long serialVersionUID = 1L;
    public InvalidBidException(String message) { super(message); }
}
