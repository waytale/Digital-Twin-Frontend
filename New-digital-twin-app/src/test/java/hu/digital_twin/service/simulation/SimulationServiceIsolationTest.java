package hu.digital_twin.service.simulation;

import hu.digital_twin.exception.SimulationException;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.strategy.BaselineSimulationStrategy;
import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimulationServiceIsolationTest {

    private final BaselineSimulationStrategy strategy = mock(BaselineSimulationStrategy.class);
    private final SimulationService service = new SimulationService(
            null, null, null,
            new SimulationLifecycleManager(null, null, null, null, null),
            null, null, null,
            strategy,
            mock(hu.digital_twin.strategy.PredictionWithoutScalingStrategy.class),
            mock(hu.digital_twin.strategy.PredictionWithScalingStrategy.class));

    @AfterEach
    void cleanUp() {
        Timed.resetTimed();
    }

    @Test
    void failedSimulationLeavesNoRecurringEventsBehind() throws Exception {
        when(strategy.execute(any())).thenAnswer(invocation -> {
            new RecurringEvent();
            throw new SimulationException("failed", new IllegalStateException());
        });

        assertThrows(SimulationException.class, () -> service.doBaseline(new RequestData()));

        // Bent maradt ismétlődő esemény esetén a simulateUntilLastEvent() végtelen ciklus lenne
        assertEquals(-1, Timed.getNextFire());
        assertEquals(0, Timed.getFireCount());
    }

    @Test
    void simulationsNeverOverlap() throws Exception {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger maxRunning = new AtomicInteger();
        when(strategy.execute(any())).thenAnswer(invocation -> {
            maxRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
            Thread.sleep(50);
            running.decrementAndGet();
            return "{}";
        });

        CompletableFuture<?>[] runs = new CompletableFuture<?>[4];
        for (int i = 0; i < runs.length; i++) {
            runs[i] = CompletableFuture.runAsync(() -> {
                try {
                    service.doBaseline(new RequestData());
                } catch (SimulationException exception) {
                    throw new IllegalStateException(exception);
                }
            });
        }
        CompletableFuture.allOf(runs).get(10, TimeUnit.SECONDS);

        assertEquals(1, maxRunning.get());
    }

    private static class RecurringEvent extends Timed {
        RecurringEvent() {
            subscribe(1000);
        }

        @Override
        public void tick(long fires) {
        }
    }
}
