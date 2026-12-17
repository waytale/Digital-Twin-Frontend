package hu.digital_twin.service.simulation;

import hu.digital_twin.model.RequestData;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScalingRecommendationServiceTest {

    @Test
    void launchTimeFollowsTheFiveSecondReadingInterval() {
        RequestData request = new RequestData();
        request.setThreshold(0.8);
        request.setVmsCount(1);

        List<Map<String, Object>> recommendations = new ScalingRecommendationService()
                .recommend(request, Map.of("vm-1", List.of(10.0, 10.0, 90.0)));

        assertEquals(1, recommendations.size());
        assertEquals(10, recommendations.get(0).get("recommendedLaunchAtSeconds"));
    }
}
