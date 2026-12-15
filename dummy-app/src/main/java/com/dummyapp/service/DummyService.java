package com.dummyapp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

/**
 * Service osztály, amely periodikusan elküldi a JSON fájlokat a Digital Twin API-nak.
 */
@Service
public class DummyService {

    private static final String DATA_FOLDER = "src/main/resources/data";
    private static final String API_URL = "http://localhost:8080/simulator/request";
    private static final String APP_ID_HEADER = "X-Tenant-ID";
    private static final String APP_ID = "default";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<File> jsonFiles = new ArrayList<>();

    private int currentFileIndex = 0;

    private final Object generationLock = new Object();
    private GenerationState generationState = GenerationState.idle();
    public DummyService() {
        loadJsonFiles(DATA_FOLDER);
    }

    /**
     * Betölti a JSON fájlokat egy adott mappából.
     */
    private void loadJsonFiles(String folderPath) {
        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            System.err.println("Invalid folder path: " + folderPath);
            return;
        }

        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".json"));
        if (files != null) {
            jsonFiles.addAll(Arrays.asList(files));
        } else {
            System.err.println("No JSON files found in: " + folderPath);
        }
    }

    /**
     * 5 másodpercenként elküldi a következő JSON fájlt az API-nak.
     */
    @Scheduled(fixedRate = 100)
    public void sendRequest() {
        synchronized (generationLock) {
            if (!generationState.running
                    || System.currentTimeMillis() < generationState.nextSendAt) {
                return;
            }
            if (System.currentTimeMillis() >= generationState.endsAt) {
                generationState.running = false;
                generationState.status = "COMPLETED";
                generationState.progressPercent = 100;
                return;
            }

            generationState.generatedMessages++;
            try {
                sendGeneratedUpdate(
                        generationState.template,
                        System.currentTimeMillis() - generationState.startedAt
                );
                generationState.transmittedMessages++;
                generationState.status = "RUNNING";
            } catch (Exception exception) {
                generationState.status = "FAILED";
                generationState.error = exception.getMessage();
                generationState.running = false;
                return;
            }

            long now = System.currentTimeMillis();
            generationState.nextSendAt = now + generationState.samplingMs;
            generationState.progressPercent = Math.min(
                    100,
                    ((now - generationState.startedAt) * 100.0)
                            / Math.max(1, generationState.durationMs)
            );
        }
    }

    public Map<String, Object> startGeneration(JsonNode configuration) {
        long durationSeconds = profileDurationSeconds(configuration);
        long samplingSeconds = profileSamplingSeconds(configuration);
        synchronized (generationLock) {
            if (generationState.running) {
                throw new IllegalStateException("Data generation is already running.");
            }
            long now = System.currentTimeMillis();
            generationState = GenerationState.running(
                    configuration.deepCopy(),
                    now,
                    durationSeconds * 1000L,
                    samplingSeconds * 1000L
            );
            return generationState.asResponse();
        }
    }

    public Map<String, Object> stopGeneration() {
        synchronized (generationLock) {
            if (generationState.running) {
                generationState.running = false;
                generationState.status = "STOPPED";
            }
            return generationState.asResponse();
        }
    }

    public Map<String, Object> getGenerationStatus() {
        synchronized (generationLock) {
            if (generationState.running) {
                long now = System.currentTimeMillis();
                generationState.progressPercent = Math.min(
                        100,
                        ((now - generationState.startedAt) * 100.0)
                                / Math.max(1, generationState.durationMs)
                );
            }
            return generationState.asResponse();
        }
    }

    private void sendGeneratedUpdate(JsonNode template, long elapsedMs) {
        ObjectNode payload = template.deepCopy();
        payload.put("requestType", "UPDATE");
        payload.put("timestamp", java.time.Instant.now().toString());
        payload.put("elapsedSeconds", elapsedMs / 1000.0);
        JsonNode profiles = payload.get("loadProfiles");
        JsonNode vmData = payload.get("vmData");
        if (vmData instanceof ArrayNode vmArray) {
            for (JsonNode vm : vmArray) {
                if (vm instanceof ObjectNode vmObject) {
                    String profileId = vm.path("loadProfileId").asText();
                    JsonNode profile = findProfile(profiles, profileId);
                    vmObject.put("usage", calculateLoad(profile, elapsedMs));
                }
            }
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set(APP_ID_HEADER, APP_ID);
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        restTemplate.postForEntity(API_URL, new HttpEntity<>(payload.toString(), headers), String.class);
    }

    private JsonNode findProfile(JsonNode profiles, String profileId) {
        if (profiles instanceof ArrayNode profileArray) {
            for (JsonNode profile : profileArray) {
                if (profileId.equals(profile.path("id").asText())) {
                    return profile;
                }
            }
        }
        return null;
    }

    private double calculateLoad(JsonNode profile, long elapsedMs) {
        if (profile == null) {
            return 0;
        }
        double start = profile.path("startLoad").asDouble(0);
        double end = profile.path("endLoad").asDouble(start);
        int duration = Math.max(1, profile.path("durationSeconds").asInt(60));
        int sampling = Math.max(1, profile.path("samplingSeconds").asInt(5));
        int sampleIndex = (int) Math.max(0, elapsedMs / (sampling * 1000L));
        int elapsedSeconds = sampleIndex * sampling;
        double progress = Math.min(1, elapsedSeconds / (double) duration);
        return switch (profile.path("type").asText("CONSTANT")) {
            case "RAMP_UP" -> start + (end - start) * progress;
            case "RAMP_DOWN" -> end + (start - end) * progress;
            case "SPIKE" -> isSpikeActive(profile, elapsedSeconds)
                    ? profile.path("spikeIntensity").asDouble(100) : start;
            case "RANDOM" -> {
                long seed = profile.path("randomSeed").asLong(0);
                java.util.Random random = new java.util.Random(seed + sampleIndex);
                double min = profile.path("randomMinLoad").asDouble(0);
                double max = profile.path("randomMaxLoad").asDouble(100);
                double center = min + random.nextDouble() * Math.max(0, max - min);
                double variation = (random.nextDouble() - 0.5)
                        * 2 * profile.path("randomness").asDouble(20);
                yield Math.max(min, Math.min(max, center + variation));
            }
            default -> start;
        };
    }

    private long profileDurationSeconds(JsonNode configuration) {
        JsonNode configuredDuration = configuration.path("scenarioDurationSeconds");
        if (configuredDuration.canConvertToLong() && configuredDuration.asLong() > 0) {
            return configuredDuration.asLong();
        }

        JsonNode profiles = configuration.path("loadProfiles");
        long duration = 1;
        if (profiles.isArray()) {
            for (JsonNode profile : profiles) {
                duration = Math.max(
                        duration,
                        positiveInt(profile, "durationSeconds", 60)
                );
            }
        }
        return Math.max(1, duration);
    }

    private long profileSamplingSeconds(JsonNode configuration) {
        JsonNode profiles = configuration.path("loadProfiles");
        long sampling = configuration.has("samplingSeconds")
                ? Math.max(1, configuration.path("samplingSeconds").asLong())
                : Long.MAX_VALUE;
        if (profiles.isArray()) {
            for (JsonNode profile : profiles) {
                sampling = Math.min(
                        sampling,
                        Math.max(1, profile.path("samplingSeconds").asLong(5))
                );
            }
        }
        return Math.max(1, sampling == Long.MAX_VALUE ? 5 : sampling);
    }

    private boolean isSpikeActive(JsonNode profile, int second) {
        JsonNode starts = profile.path("spikeStartSeconds");
        if (!starts.isArray() || starts.size() == 0) {
            int duration = Math.max(1, profile.path("durationSeconds").asInt(60));
            int count = Math.max(1, profile.path("spikeCount").asInt(1));
            double slot = duration / (double) count;
            return second % duration < slot;
        }
        for (JsonNode start : starts) {
            double spikeStart = start.asDouble();
            if (second >= spikeStart
                    && second < spikeStart + profile.path("spikeDurationSeconds").asDouble(1)) {
                return true;
            }
        }
        return false;
    }

    private int positiveInt(JsonNode node, String field, int fallback) {
        return Math.max(1, node.path(field).asInt(fallback));
    }

    private static final class GenerationState {
        private boolean running;
        private String status;
        private String error;
        private JsonNode template;
        private long startedAt;
        private long endsAt;
        private long nextSendAt;
        private long durationMs;
        private long samplingMs;
        private int generatedMessages;
        private int transmittedMessages;
        private double progressPercent;

        private static GenerationState idle() {
            GenerationState state = new GenerationState();
            state.status = "IDLE";
            return state;
        }

        private static GenerationState running(
                JsonNode template,
                long startedAt,
                long durationMs,
                long samplingMs
        ) {
            GenerationState state = new GenerationState();
            state.running = true;
            state.status = "RUNNING";
            state.template = template;
            state.startedAt = startedAt;
            state.endsAt = startedAt + durationMs;
            state.nextSendAt = startedAt;
            state.durationMs = durationMs;
            state.samplingMs = samplingMs;
            return state;
        }

        private Map<String, Object> asResponse() {
            Map<String, Object> response = new HashMap<>();
            response.put("status", status);
            response.put("running", running);
            response.put("progressPercent", progressPercent);
            response.put("generatedMessages", generatedMessages);
            response.put("transmittedMessages", transmittedMessages);
            response.put("error", error);
            return response;
        }
    }

    /**
     * Elküldi a JSON fájl tartalmát POST kérésben.
     */
    private void sendJsonFile(File jsonFile) {
        long startTime = System.nanoTime();
        String status = "OK"; // Alapállapot
        String errorMsg = "";

        try {
            JsonNode jsonNode = objectMapper.readTree(jsonFile);
            String jsonString = objectMapper.writeValueAsString(jsonNode);

            HttpHeaders headers = new HttpHeaders();

            headers.set(APP_ID_HEADER, APP_ID);
            HttpEntity<String> requestEntity = new HttpEntity<>(jsonString, headers);

            String response = restTemplate.postForObject(API_URL, requestEntity, String.class);
            System.out.println("Sent " + jsonFile.getName() + " → Response: " + response);

        } catch (IOException e) {
            status = "ERROR";
            errorMsg = e.getMessage();
            System.err.println("Failed to send file: " + jsonFile.getName());
            e.printStackTrace();
        } finally {
            long endTime = System.nanoTime();

            // Időtartam kiszámolása milliszekundumban (tizedes pontossággal)
            double durationMs = (endTime - startTime) / 1_000_000.0;

            saveMetricsToCsv(jsonFile.getName(), durationMs, status, errorMsg);
        }
    }

    private void saveMetricsToCsv(String filename, double duration, String status, String errorMsg) {
        try {
            // A fájlnév dinamikusan az APP_ID alapján (pl. metrics_client_1.csv)
            // Tisztítjuk az APP_ID-t, hogy fájlnév-barát legyen
            String safeAppId = APP_ID.replaceAll("[^a-zA-Z0-9.-]", "_");
            String csvFileName = "metrics_" + safeAppId + ".csv";
            Path path = Paths.get(csvFileName);

            // Aktuális időpont a loghoz
            String timeStamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME);

            // CSV sor összeállítása: Időpont;Fájlnév;Válaszidő(ms);Státusz;Hiba
            String csvLine = String.format("%s;%s;%.2f;%s;%s%n",
                    timeStamp, filename, duration, status, errorMsg);

            // Ha a fájl még nem létezik, hozzuk létre és írjuk bele a FEJLÉCET is
            if (!Files.exists(path)) {
                String header = "Time;Filename;Latency_ms;Status;Error_Message\n";
                Files.writeString(path, header, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            }

            // Adat hozzáfűzése a fájl végéhez (APPEND)
            Files.writeString(path, csvLine, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            System.out.println("Logged to " + csvFileName + ": " + duration + "ms");

        } catch (IOException e) {
            System.err.println("CRITICAL: Nem sikerült írni a CSV fájlt! " + e.getMessage());
        }
    }
}
