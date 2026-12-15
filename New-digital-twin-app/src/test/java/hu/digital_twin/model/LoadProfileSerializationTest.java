package hu.digital_twin.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LoadProfileSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesProfileIdAsJsonIdWithoutExposingDatabaseId() throws Exception {
        LoadProfile profile = new LoadProfile();
        profile.setProfileId("profile-1");

        Experiment experiment = new Experiment();
        experiment.setLoadProfiles(List.of(profile));

        JsonNode profileJson = objectMapper
                .readTree(objectMapper.writeValueAsBytes(List.of(experiment)))
                .path(0)
                .path("loadProfiles")
                .path(0);

        assertEquals("profile-1", profileJson.path("id").asText());
        assertFalse(profileJson.has("databaseId"));
    }

    @Test
    void deserializesProfileIdFromJsonId() throws Exception {
        LoadProfile profile = objectMapper.readValue(
                """
                        {"id":"profile-1"}
                        """,
                LoadProfile.class
        );

        assertEquals("profile-1", profile.getProfileId());
    }
}
