package com.auction.exception;

/** Checked business exception: submitted bid does not meet the next-bid rule. */
public class BidTooLowException extends InvalidBidException {
    private static final long serialVersionUID = 1L;
    public BidTooLowException(String message) { super(message); }
}
