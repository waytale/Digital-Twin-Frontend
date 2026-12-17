package hu.digital_twin.service.prediction;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import hu.digital_twin.context.TenantContext;
import hu.digital_twin.exception.PredictionException;
import hu.digital_twin.model.RequestData;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Predikciós szolgáltatás, amely gépi tanulási modellt hív meg Python szkripttel.
 * Jelenleg lineáris regressziós modellre épülő CPU-terhelés előrejelzésre használják.
 */
@Service
public class PredictionService {

    /**
     * Python alapú gépi tanulási modell meghívása terhelés-előrejelzéshez.
     * A paraméterek alapján elindítja a szkriptet, majd JSON formátumban várja az előrejelzéseket.
     *
     * @param requestData Predikciós paraméterek
     * @return VM-enkénti terhelési előrejelzések (map VM név és a hozzátartozó terhelési értékek listája)
     */
    public Map<String, List<Double>> predict(RequestData requestData) {
        String modelType = toPythonModelType(requestData.getModelType());
        if (requestData.getBasedOnLast() <= 0
                || requestData.getPredictionLength() <= 0
                || requestData.getVmsCount() <= 0) {
            throw new PredictionException("Prediction settings must be greater than zero.");
        }

        String scriptPath = "src/main/resources/scripts/prediction_new.py";
        String pythonExecutable = resolvePythonExecutable(
                System.getenv("DIGITAL_TWIN_PYTHON"),
                Path.of("").toAbsolutePath()
        );
        ProcessBuilder processBuilder = new ProcessBuilder(
                pythonExecutable, scriptPath,
                toDatabaseFeature(requestData.getFeatureName()),
                Integer.toString(requestData.getBasedOnLast() * 12),
                Integer.toString(requestData.getPredictionLength() * 60),
                Integer.toString(requestData.getVmsCount()),
                TenantContext.getTenantId(),
                modelType
        );
        processBuilder.redirectErrorStream(true);

        StringBuilder output = new StringBuilder();
        StringBuilder jsonData = new StringBuilder();
        boolean jsonStarted = false;
        boolean jsonEnded = false;

        try {
            Process process = processBuilder.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append(System.lineSeparator());
                    if (line.equals("JSON_DATA_START")) {
                        jsonStarted = true;
                        continue;
                    }
                    if (line.equals("JSON_DATA_END")) {
                        jsonEnded = true;
                        continue;
                    }
                    if (jsonStarted && !jsonEnded) {
                        jsonData.append(line);
                    }
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                String detail = output.toString().lines()
                        .map(String::trim)
                        .filter(line -> !line.isEmpty())
                        .reduce((first, second) -> second)
                        .orElse("No diagnostic output was produced.");
                throw new PredictionException(
                        "Prediction script failed with exit code " + exitCode + ": " + detail);
            }
            if (!jsonStarted || !jsonEnded || jsonData.isEmpty()) {
                throw new PredictionException("Prediction script returned no prediction data.");
            }
            return new ObjectMapper().readValue(
                    jsonData.toString(),
                    new TypeReference<Map<String, List<Double>>>() {});
        } catch (IOException exception) {
            throw new PredictionException(
                    "Could not run or read the prediction script: " + exception.getMessage(),
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PredictionException("Prediction request was interrupted.", exception);
        }
    }

    static String resolvePythonExecutable(String configuredPython, Path appDirectory) {
        if (configuredPython != null && !configuredPython.isBlank()) {
            return configuredPython;
        }

        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        Path virtualEnvironmentPython = appDirectory.resolve(".venv").resolve(
                windows ? Path.of("Scripts", "python.exe") : Path.of("bin", "python")
        );
        if (Files.isExecutable(virtualEnvironmentPython)) {
            return virtualEnvironmentPython.toAbsolutePath().toString();
        }
        return "python";
    }

    /**
     * A felület "CPU" jellemzője a CPU-terhelést jelenti, amit a vm_data.usage oszlop tárol.
     * (A vm_data.cpu oszlop a magok száma.)
     */
    static String toDatabaseFeature(String featureName) {
        return "cpu".equalsIgnoreCase(featureName) ? "usage" : featureName;
    }

    static String toPythonModelType(String modelType) {
        if (modelType == null || modelType.isBlank()) {
            throw new PredictionException("A prediction model must be selected.");
        }
        return switch (modelType.trim().toLowerCase(Locale.ROOT)) {
            case "linear_regression", "lr" -> "lr";
            case "random_forest", "rf" -> "rf";
            case "arima" -> "arima";
            default -> throw new PredictionException(
                    "Unsupported prediction model: " + modelType);
        };
    }
}
