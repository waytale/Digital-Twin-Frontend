package hu.digital_twin.service.simulation;

import hu.digital_twin.model.SimulationRun;
import hu.digital_twin.model.SimulationRunRepository;
import hu.digital_twin.model.SimulationRunStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SimulationRunService {
    private final SimulationRunRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public SimulationRunService(SimulationRunRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String create(String simulationType, String experimentId) {
        SimulationRun run = new SimulationRun();
        run.setSimulationType(simulationType);
        run.setExperimentId(experimentId);
        run.setStatus(SimulationRunStatus.RUNNING);
        run.setStartedAt(LocalDateTime.now());
        return String.valueOf(repository.save(run).getId());
    }

    @Transactional
    public void complete(String id, Object result) {
        SimulationRun run = required(id);
        run.setStatus(SimulationRunStatus.COMPLETED);
        run.setCompletedAt(LocalDateTime.now());
        if (result instanceof Map<?, ?> values) {
            run.setRuntimeMs(number(values.get("runtimeMs"), values.get("runtime_ms")));
            run.setTotalIotCostUsd(number(values.get("totalIotCostUsd"), values.get("total_iot_cost_usd")));
            run.setTotalEnergyConsumptionKwh(number(values.get("totalEnergyConsumptionKwh"), values.get("total_energy_consumption_kwh")));
            run.setTotalMovedDataMb(number(values.get("totalMovedDataMb"), values.get("total_moved_data_mb")));
            run.setTotalVmTasksSimulated(longNumber(values.get("totalVmTasksSimulated"), values.get("total_vm_tasks_simulated")));
            run.setNumberOfVmsUtilized(intNumber(values.get("numberOfVmsUtilized"), values.get("number_of_vms_utilized")));
            run.setAverageTaskCompletionTimeMs(number(values.get("averageTaskCompletionTimeMs"), values.get("average_task_completion_time_ms")));
            run.setTaskCompletionTimeP95Ms(number(values.get("taskCompletionTimeP95Ms"), values.get("task_completion_time_p95_ms")));
            run.setOverdueTaskCount(intNumber(values.get("overdueTaskCount"), values.get("overdue_task_count")));
            run.setOverdueTaskRate(number(values.get("overdueTaskRate"), values.get("overdue_task_rate")));
            run.setTaskDeadlineMs(longNumber(values.get("taskDeadlineMs"), values.get("task_deadline_ms")));
            Object distribution = values.get("taskCompletionTimeDistributionMs");
            if (distribution == null) {
                distribution = values.get("task_completion_time_distribution_ms");
            }
            if (distribution != null) {
                try {
                    run.setTaskCompletionTimeDistributionJson(objectMapper.writeValueAsString(distribution));
                } catch (JsonProcessingException exception) {
                    throw new IllegalArgumentException("A task-idő eloszlás nem menthető.", exception);
                }
            }
        }
        repository.save(run);
    }

    @Transactional
    public void fail(String id, Exception exception) {
        SimulationRun run = required(id);
        run.setStatus(SimulationRunStatus.FAILED);
        run.setCompletedAt(LocalDateTime.now());
        run.setErrorMessage(exception.getMessage());
        repository.save(run);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> find(String id) {
        return repository.findById(Long.valueOf(id)).map(this::toMap).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> findAll() {
        List<Map<String, Object>> result = new ArrayList<>();
        repository.findAll().forEach(run -> result.add(toMap(run)));
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> findByExperimentId(String experimentId) {
        List<Map<String, Object>> result = new ArrayList<>();
        repository.findByExperimentId(experimentId).forEach(run -> result.add(toMap(run)));
        return result;
    }

    private SimulationRun required(String id) {
        return repository.findById(Long.valueOf(id))
                .orElseThrow(() -> new IllegalArgumentException("Ismeretlen szimulációs futás: " + id));
    }

    private Map<String, Object> toMap(SimulationRun run) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("runId", String.valueOf(run.getId()));
        result.put("simulationType", run.getSimulationType());
        result.put("status", run.getStatus().name());
        result.put("startedAt", run.getStartedAt());
        result.put("completedAt", run.getCompletedAt());
        result.put("experimentId", run.getExperimentId());
        result.put("errorMessage", run.getErrorMessage());
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("runtimeMs", valueOrZero(run.getRuntimeMs()));
        metrics.put("runtimeMinutes", valueOrZero(run.getRuntimeMs()) / 60000);
        metrics.put("runtimeHours", valueOrZero(run.getRuntimeMs()) / 3600000);
        metrics.put("totalIotCostUsd", valueOrZero(run.getTotalIotCostUsd()));
        metrics.put("totalEnergyConsumptionKwh", valueOrZero(run.getTotalEnergyConsumptionKwh()));
        metrics.put("totalMovedDataMb", valueOrZero(run.getTotalMovedDataMb()));
        metrics.put("totalVmTasksSimulated", valueOrZero(run.getTotalVmTasksSimulated()));
        metrics.put("numberOfVmsUtilized", valueOrZero(run.getNumberOfVmsUtilized()));
        metrics.put("averageTaskCompletionTimeMs", valueOrZero(run.getAverageTaskCompletionTimeMs()));
        metrics.put("taskCompletionTimeP95Ms", valueOrZero(run.getTaskCompletionTimeP95Ms()));
        metrics.put("overdueTaskCount", valueOrZero(run.getOverdueTaskCount()));
        metrics.put("overdueTaskRate", valueOrZero(run.getOverdueTaskRate()));
        metrics.put("taskDeadlineMs", valueOrZero(run.getTaskDeadlineMs()));
        if (run.getTaskCompletionTimeDistributionJson() != null) {
            try {
                metrics.put("taskCompletionTimeDistributionMs",
                        objectMapper.readValue(run.getTaskCompletionTimeDistributionJson(), Map.class));
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException("A task-idő eloszlás nem olvasható.", exception);
            }
        }
        result.put("result", metrics);
        return result;
    }

    private Double number(Object first, Object second) {
        Object value = first != null ? first : second;
        return value instanceof Number number ? number.doubleValue() : null;
    }

    private Long longNumber(Object first, Object second) {
        Double value = number(first, second);
        return value == null ? null : value.longValue();
    }

    private Integer intNumber(Object first, Object second) {
        Double value = number(first, second);
        return value == null ? null : value.intValue();
    }

    private double valueOrZero(Number value) {
        return value == null ? 0 : value.doubleValue();
    }
}
