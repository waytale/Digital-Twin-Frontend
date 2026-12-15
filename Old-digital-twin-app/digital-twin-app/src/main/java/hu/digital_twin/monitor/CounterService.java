package hu.digital_twin.monitor;

import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class CounterService {
    private final AtomicInteger safeCounter = new AtomicInteger(0);

    public void increment() {
        safeCounter.incrementAndGet(); // Biztonságos növelés
    }

    // Metódusok az eredmény lekérdezéséhez
    public int getSafeCount() {
        return safeCounter.get();
    }

    public void reset() {
        safeCounter.set(0);
    }
}
