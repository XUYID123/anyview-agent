package com.anyview.scheme.exception;

/**
 * @author dada
 * @date 2021/7/15-22:51
 */
public class ImportantErrorException extends RuntimeException {
    public ImportantErrorException(String message) {
        super(message);
    }
}
