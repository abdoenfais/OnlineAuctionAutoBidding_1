package com.auction.exception;

/** Checked business exception: wallet cannot cover the required reservation. */
public class InsufficientDepositException extends Exception {
    private static final long serialVersionUID = 1L;
    public InsufficientDepositException(String message) { super(message); }
}
