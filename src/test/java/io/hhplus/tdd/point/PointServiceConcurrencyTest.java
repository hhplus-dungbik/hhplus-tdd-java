package io.hhplus.tdd.point;

import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public record PointServiceConcurrencyTest(PointService pointService, UserPointTable userPointTable) {

    /**
     * 정상적인 충전 요청이 동시 다발적으로 들어와도
     * 모든 요청이 성공하고 누적 포인트가 올바르게 반영되는지 검증하기 위함.
     */
    @Test
    public void charge() throws InterruptedException {
        Long userId = 1L;
        long chargeAmount = 100;
        int threadCount = 30;

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executorService.execute(() -> {
                try {
                    pointService.charge(userId, chargeAmount);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();

        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(failCount.get()).isEqualTo(0);

        UserPoint result = userPointTable.selectById(1L);
        assertThat(result.point().amount()).isEqualTo(chargeAmount * threadCount);
    }

    /**
     * 충분한 포인트가 있는 상황에서 동시에 여러 사용 요청이 들어왔을 때
     * 모두 정상 처리되고 최종 잔액이 0으로 정확히 반영되는지 검증하기 위함.
     */
    @Test
    public void use() throws InterruptedException {
        long userId = 2L;
        long useAmount = 100;
        int threadCount = 30;

        userPointTable.insertOrUpdate(userId, new Point(useAmount * threadCount));

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executorService.execute(() -> {
                try {
                    pointService.use(userId, useAmount);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();

        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(failCount.get()).isEqualTo(0);

        UserPoint result = userPointTable.selectById(2L);
        assertThat(result.point().amount()).isEqualTo(0);
    }
}
