package io.hhplus.tdd.point;

import io.hhplus.tdd.point.exception.InsufficientPointException;
import io.hhplus.tdd.point.exception.InvalidPointAmountException;

public record Point(long amount) {
    public Point {
        if (amount < 0) {
            throw new InsufficientPointException();
        }
    }

    public Point charge(long amount) {
        if (amount <= 0) {
            throw new InvalidPointAmountException();
        }

        return new Point(this.amount + amount);
    }

    public Point use(long amount) {
        if (amount <= 0) {
            throw new InvalidPointAmountException();
        }

        return new Point(this.amount - amount);
    }
}
