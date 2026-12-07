package com.tf.stock.common.external.etf;

public class EtfClosingPriceLookupException extends RuntimeException {

    public EtfClosingPriceLookupException(String message) {
        super(message);
    }

    public EtfClosingPriceLookupException(String message, Throwable cause) {
        super(message, cause);
    }
}
