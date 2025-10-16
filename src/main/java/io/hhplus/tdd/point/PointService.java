package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import io.hhplus.tdd.point.exception.InsufficientPointException;
import io.hhplus.tdd.point.exception.InvalidPointAmountException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PointService {
    private final UserPointTable userPointTable;
    private final PointHistoryTable pointHistoryTable;

    public UserPoint charge(Long userId, long amount) {
        if (amount <= 0) {
            throw new InvalidPointAmountException();
        }

        UserPoint userPoint = userPointTable.selectById(userId);

        long updatedPoint = userPoint.point() + amount;

        pointHistoryTable.insert(userId, amount, TransactionType.CHARGE, System.currentTimeMillis());

        return userPointTable.insertOrUpdate(userId, updatedPoint);
    }

    public UserPoint find(Long userId) {
        return userPointTable.selectById(userId);
    }

    public UserPoint use(long userId, long amount) {
        if (amount <= 0) {
            throw new InvalidPointAmountException();
        }

        UserPoint userPoint = userPointTable.selectById(userId);

        if (userPoint.point() < amount) {
            throw new InsufficientPointException();
        }

        long updatedPoint = userPoint.point() - amount;

        pointHistoryTable.insert(userId, amount, TransactionType.USE, System.currentTimeMillis());

        return userPointTable.insertOrUpdate(userId, updatedPoint);
    }

    public List<PointHistory> findHistories(long userId) {
        return pointHistoryTable.selectAllByUserId(userId);
    }
}
