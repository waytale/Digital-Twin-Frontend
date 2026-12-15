package hu.digital_twin.service.simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A szimuláció során mért és összegzett metrikák nyilvántartására szolgáló osztály.
 * Tárolja az összesített energiafogyasztást, mozgatott adatmennyiséget és feldolgozott feladatok számát.
 */
public class SimulationMetrics {

    // Teljes energiafogyasztás kilowattórában (kWh)
    private double totalEnergyConsumption = 0.0;

    // Összes áthelyezett adat mennyisége (MB)
    private int totalMovedData = 0;

    // Összes végrehajtott feladat száma
    private int totalTasks = 0;
    private final List<Long> taskCompletionTimesMs = new ArrayList<>();
    private long taskDeadlineMs = 60_000L;

    /**
     * Az összes metrika nullázása – új szimulációhoz használatos.
     */
    public void reset() {
        totalEnergyConsumption = 0.0;
        totalMovedData = 0;
        totalTasks = 0;
        taskCompletionTimesMs.clear();
    }

    /**
     * Energiafogyasztás hozzáadása az aktuális összeghez.
     * @param energy fogyasztott energia (kWh)
     */
    public void addEnergyConsumption(double energy) {
        this.totalEnergyConsumption += energy;
    }

    /**
     * Mozgatott adat mennyiségének hozzáadása.
     * @param data átvitt adatmennyiség (MB)
     */
    public void addMovedData(int data) {
        this.totalMovedData += data;
    }

    /**
     * Feldolgozott feladatok számának növelése.
     * @param tasks hozzáadandó feladatszám
     */
    public void addTasks(int tasks) {
        this.totalTasks += tasks;
    }

    /**
     * Lekérdezi a szimuláció teljes energiafogyasztását.
     * @return energiafogyasztás (kWh)
     */
    public double getTotalEnergyConsumption() {
        return totalEnergyConsumption;
    }

    /**
     * Lekérdezi a teljes mozgatott adat mennyiségét.
     * @return adatmennyiség (MB)
     */
    public int getTotalMovedData() {
        return totalMovedData;
    }

    /**
     * Lekérdezi az összes végrehajtott feladat számát.
     * @return feladatok száma
     */
    public int getTotalTasks() {
        return totalTasks;
    }

    public synchronized void recordTaskCompletion(long completionTimeMs) {
        taskCompletionTimesMs.add(Math.max(0, completionTimeMs));
    }

    public synchronized double getAverageTaskCompletionTimeMs() {
        return taskCompletionTimesMs.stream()
                .mapToLong(Long::longValue)
                .average()
                .orElse(0);
    }

    public synchronized double getTaskCompletionTimeP95Ms() {
        if (taskCompletionTimesMs.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(taskCompletionTimesMs);
        Collections.sort(sorted);
        int index = Math.min(sorted.size() - 1,
                (int) Math.ceil(sorted.size() * 0.95) - 1);
        return sorted.get(index);
    }

    public synchronized int getOverdueTaskCount() {
        return (int) taskCompletionTimesMs.stream()
                .filter(time -> time > taskDeadlineMs)
                .count();
    }

    public synchronized double getOverdueTaskRate() {
        if (taskCompletionTimesMs.isEmpty()) {
            return 0;
        }
        return getOverdueTaskCount() / (double) taskCompletionTimesMs.size();
    }

    public long getTaskDeadlineMs() {
        return taskDeadlineMs;
    }

    public synchronized Map<String, Integer> getTaskCompletionTimeDistribution() {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        distribution.put("0-1000", 0);
        distribution.put("1000-5000", 0);
        distribution.put("5000-10000", 0);
        distribution.put("10000-60000", 0);
        distribution.put("over-60000", 0);
        for (long time : taskCompletionTimesMs) {
            String bucket = time <= 1000 ? "0-1000"
                    : time <= 5000 ? "1000-5000"
                    : time <= 10000 ? "5000-10000"
                    : time <= taskDeadlineMs ? "10000-60000"
                    : "over-60000";
            distribution.computeIfPresent(bucket, (key, value) -> value + 1);
        }
        return distribution;
    }
}
