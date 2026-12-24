package com.auction.exception;

/** Checked parsing exception with the original cause preserved. */
public class DataFormatException extends Exception {
    private static final long serialVersionUID = 1L;
    public DataFormatException(String message) { super(message); }
    public DataFormatException(String message, Throwable cause) { super(message, cause); }
}
