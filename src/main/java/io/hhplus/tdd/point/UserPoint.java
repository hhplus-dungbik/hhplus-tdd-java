package io.hhplus.tdd.point;

public record UserPoint(
        long id,
        Point point,
        long updateMillis
) {

    public static UserPoint empty(long id) {
        return new UserPoint(id, new Point(0), System.currentTimeMillis());
    }
}
