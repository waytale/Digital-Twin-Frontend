package hu.digital_twin.service.simulation;

import hu.digital_twin.model.RequestData;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScalingRecommendationService {
    public List<Map<String, Object>> recommend(
            RequestData requestData,
            Map<String, List<Double>> prediction
    ) {
        double thresholdPercent =
                SimulationConstants.thresholdToPercent(requestData.getThreshold());
        int currentVmCount = Math.max(1, requestData.getVmsCount());
        List<Map<String, Object>> recommendations = new ArrayList<>();

        for (Map.Entry<String, List<Double>> entry : prediction.entrySet()) {
            List<Double> values = entry.getValue();
            for (int index = 0; index < values.size(); index++) {
                double load = values.get(index);
                if (load < thresholdPercent) {
                    continue;
                }
                Map<String, Object> recommendation = new LinkedHashMap<>();
                recommendation.put("vmName", entry.getKey());
                recommendation.put("action", "SCALE_OUT");
                recommendation.put("recommendedLaunchAtSeconds",
                        index * SimulationConstants.SECONDS_PER_READING);
                recommendation.put("predictedLoad", load);
                recommendation.put("threshold", thresholdPercent);
                recommendation.put("currentVmCount", currentVmCount);
                recommendation.put(
                        "recommendedVmCount",
                        currentVmCount + Math.max(1, (int) Math.ceil(load / 100))
                );
                recommendation.put(
                        "reason",
                        "A predicted VM load reaches the configured scaling threshold."
                );
                recommendations.add(recommendation);
            }
        }
        return recommendations;
    }
}
