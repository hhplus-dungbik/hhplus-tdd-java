package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.locks.Lock;

@Service
@RequiredArgsConstructor
public class PointService {
    private final UserPointTable userPointTable;
    private final PointHistoryTable pointHistoryTable;
    private final LockManager lockManager;

    public UserPoint charge(Long userId, long amount) {
        Lock lock = lockManager.getLockForUser(userId);
        try {
            lock.lock();

            UserPoint userPoint = userPointTable.selectById(userId);

            Point updatedPoint = userPoint.point().charge(amount);

            pointHistoryTable.insert(userId, amount, TransactionType.CHARGE, System.currentTimeMillis());

            return userPointTable.insertOrUpdate(userId, updatedPoint);
        } finally {
            lock.unlock();
        }
    }

    public UserPoint find(Long userId) {
        return userPointTable.selectById(userId);
    }

    public UserPoint use(long userId, long amount) {
        Lock lock = lockManager.getLockForUser(userId);
        try {
            lock.lock();

            UserPoint userPoint = userPointTable.selectById(userId);

            Point updatedPoint = userPoint.point().use(amount);

            pointHistoryTable.insert(userId, amount, TransactionType.USE, System.currentTimeMillis());

            return userPointTable.insertOrUpdate(userId, updatedPoint);
        } finally {
            lock.unlock();
        }
    }

    public List<PointHistory> findHistories(long userId) {
        return pointHistoryTable.selectAllByUserId(userId);
    }
}
