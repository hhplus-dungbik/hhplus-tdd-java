package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import io.hhplus.tdd.point.exception.InvalidPointAmountException;
import io.hhplus.tdd.point.exception.InsufficientPointException;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PointServiceUnitTest {

    @InjectMocks
    PointService pointService;

    @Mock
    UserPointTable userPointTable;

    @Mock
    PointHistoryTable pointHistoryTable;

    @Mock
    LockManager lockManager;

    @Nested
    class Charge {

        /**
         * 사용자 포인트가 존재하지 않을 경우 포인트 충전이 제대로 되는지 검증하기 위함.
         */
        @Test
        public void shouldReturnChargedUserPoint_whenUserPointDoesNotExist() {
            long userId = 1L;
            long chargePoint = 100000L;

            UserPoint expectedUserPoint = new UserPoint(userId, new Point(chargePoint), System.currentTimeMillis());

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(UserPoint.empty(userId));
            when(userPointTable.insertOrUpdate(userId, new Point(chargePoint))).thenReturn(expectedUserPoint);

            UserPoint result = pointService.charge(userId, chargePoint);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.point().amount()).isEqualTo(chargePoint);

            verify(pointHistoryTable, times(1))
                    .insert(eq(userId), eq(chargePoint), eq(TransactionType.CHARGE), anyLong());
        }

        /**
         * 이미 사용자 포인트가 있을 때 충전 포인트가 기존 포인트에 정상적으로 더해지는지 확인하기 위함.
         */
        @Test
        public void shouldReturnChargedUserPoint_whenUserPointExist() {
            long userId = 1L;
            long chargePoint = 100000L;
            long existingPoint = 10000L;
            long expectedPoint = existingPoint + chargePoint;

            UserPoint existingUserPoint = new UserPoint(userId, new Point(existingPoint), System.currentTimeMillis());
            UserPoint expectedUserPoint = new UserPoint(userId, new Point(expectedPoint), System.currentTimeMillis());

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(existingUserPoint);
            when(userPointTable.insertOrUpdate(userId, new Point(expectedPoint))).thenReturn(expectedUserPoint);

            UserPoint result = pointService.charge(userId, chargePoint);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.point().amount()).isEqualTo(expectedPoint);

            verify(pointHistoryTable, times(1))
                    .insert(eq(userId), eq(chargePoint), eq(TransactionType.CHARGE), anyLong());
        }

        /**
         * 음수 충전 금액 입력 시 비정상적인 요청을 방지하는지 검증하기 위함.
         */
        @Test
        public void shouldThrowInvalidPointAmountException_whenChargePointIsNegative() {
            long userId = 1L;
            long negativeChargePoint = -1000L;

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(UserPoint.empty(userId));

            assertThatThrownBy(() -> pointService.charge(userId, negativeChargePoint))
                    .isInstanceOf(InvalidPointAmountException.class);
        }
    }

    @Nested
    class Find {

        /**
         * 사용자 포인트가 있을 때 포인트 조회 기능이 정상적으로 동작하는지 검증하기 위함.
         */
        @Test
        public void shouldReturnUserPoint_whenUserPointExist() {
            long userId = 1L;
            long expectedPoint = 100000L;

            UserPoint expectedUserPoint = new UserPoint(userId, new Point(expectedPoint), System.currentTimeMillis());

            when(userPointTable.selectById(userId)).thenReturn(expectedUserPoint);

            UserPoint result = pointService.find(userId);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.point().amount()).isEqualTo(expectedPoint);
        }

        /**
         * 사용자 포인트가 없을 때 빈 포인트 반환으로 에러 없이 처리하는지 확인하기 위함.
         */
        @Test
        public void shouldReturnEmptyUserPoint_whenUserPointDoesNotExist() {
            long userId = 1L;

            UserPoint expectedUserPoint = UserPoint.empty(userId);

            when(userPointTable.selectById(userId)).thenReturn(expectedUserPoint);

            UserPoint result = pointService.find(userId);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.point().amount()).isEqualTo(0L);
        }
    }

    @Nested
    class Use {

        /**
         * 사용자가 충분한 포인트를 보유하고 있을 때 포인트가 정상 차감되는지 검증하기 위함.
         */
        @Test
        public void shouldReturnUsedUserPoint_whenUserHasEnoughPoints() {
            long userId = 1L;
            long usePoint = 10000L;
            long existingPoint = 100000L;
            long expectedPoint = existingPoint - usePoint;

            UserPoint existingUserPoint = new UserPoint(userId, new Point(existingPoint), System.currentTimeMillis());
            UserPoint expectedUserPoint = new UserPoint(userId, new Point(expectedPoint), System.currentTimeMillis());

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(existingUserPoint);
            when(userPointTable.insertOrUpdate(userId, new Point(expectedPoint))).thenReturn(expectedUserPoint);

            UserPoint result = pointService.use(userId, usePoint);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo(userId);
            assertThat(result.point().amount()).isEqualTo(expectedPoint);

            verify(pointHistoryTable, times(1))
                    .insert(eq(userId), eq(usePoint), eq(TransactionType.USE), anyLong());
        }

        /**
         * 사용자가 보유 포인트보다 많은 양을 사용할 경우 비정상적인 요청을 방지하는지 검증하기 위함.
         */
        @Test
        public void shouldThrowInsufficientPointException_whenUserPointIsInsufficient() {
            long userId = 1L;
            long usePoint = 10000L;
            long existingPoint = 1000L;

            UserPoint existingUserPoint = new UserPoint(userId, new Point(existingPoint), System.currentTimeMillis());

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(existingUserPoint);

            assertThatThrownBy(() -> pointService.use(userId, usePoint))
                    .isInstanceOf(InsufficientPointException.class);
        }

        /**
         * 음수 사용 포인트 입력 시 비정상적인 요청을 방지하는지 검증하기 위함.
         */
        @Test
        public void shouldThrowInvalidPointAmountException_whenUsePointIsNegative() {
            long userId = 1L;
            long negativeUsePoint = -1000L;

            when(lockManager.getLockForUser(userId)).thenReturn(new ReentrantLock());
            when(userPointTable.selectById(userId)).thenReturn(UserPoint.empty(userId));

            assertThatThrownBy(() -> pointService.use(userId, negativeUsePoint))
                    .isInstanceOf(InvalidPointAmountException.class);
        }
    }

    @Nested
    class FindHistories {

        /**
         * 포인트 사용 내역이 존재할 때 모든 내역이 정확히 조회되는지 검증하기 위함.
         */
        @Test
        public void shouldReturnHistories_whenPointHistoriesExist() {
            long userId = 1L;

            List<PointHistory> expectedHistories = List.of(
                new PointHistory(1L, userId, 10000L, TransactionType.CHARGE, System.currentTimeMillis()),
                new PointHistory(2L, userId, 1000L, TransactionType.USE, System.currentTimeMillis()),
                new PointHistory(3L, userId, 2000L, TransactionType.USE, System.currentTimeMillis())
            );

            when(pointHistoryTable.selectAllByUserId(userId)).thenReturn(expectedHistories);

            List<PointHistory> result = pointService.findHistories(userId);

            assertThat(result)
                    .isNotNull()
                    .hasSize(expectedHistories.size())
                    .extracting("id", "userId", "amount", "type")
                    .containsExactlyElementsOf(
                            expectedHistories.stream()
                                    .map(h -> new Tuple(h.id(), h.userId(), h.amount(), h.type()))
                                    .toList()
                    );
        }

        /**
         * 포인트 사용 내역이 없을 때에도 빈 리스트를 반환해 정상처리 되는지 확인하기 위함.
         */
        @Test
        public void shouldReturnHistories_whenPointHistoriesNotExist() {
            long userId = 1L;

            when(pointHistoryTable.selectAllByUserId(userId)).thenReturn(List.of());

            List<PointHistory> result = pointService.findHistories(userId);

            assertThat(result).isNotNull();
            assertThat(result.size()).isEqualTo(0);
        }
    }
}
