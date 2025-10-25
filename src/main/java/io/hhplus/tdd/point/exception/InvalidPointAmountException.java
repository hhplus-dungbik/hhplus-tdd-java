package io.hhplus.tdd.point.exception;

public class InvalidPointAmountException extends RuntimeException {
    public InvalidPointAmountException() {
        super("포인트 증감량은 음수일 수 없습니다.");
    }
}
