package io.hhplus.tdd.point.exception;

public class InvalidPointAmountException extends RuntimeException {
    public InvalidPointAmountException() {
        super("올바르지 않은 포인트입니다.");
    }
}
