package hu.digital_twin.service.prediction;

import hu.digital_twin.exception.PredictionException;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PredictionServiceTest {

    @Test
    void mapsFrontendModelNamesToPythonModelNames() {
        assertEquals("lr", PredictionService.toPythonModelType("linear_regression"));
        assertEquals("rf", PredictionService.toPythonModelType("random_forest"));
        assertEquals("arima", PredictionService.toPythonModelType("ARIMA"));
    }

    @Test
    void mapsCpuFeatureToUsageColumn() {
        assertEquals("usage", PredictionService.toDatabaseFeature("CPU"));
        assertEquals("usage", PredictionService.toDatabaseFeature("usage"));
        assertEquals("ram", PredictionService.toDatabaseFeature("ram"));
    }

    @Test
    void rejectsUnsupportedModelNames() {
        assertThrows(
                PredictionException.class,
                () -> PredictionService.toPythonModelType("unsupported")
        );
    }

    @Test
    void prefersConfiguredPythonExecutable() throws IOException {
        Path appDirectory = Files.createTempDirectory("digital-twin-app");

        assertEquals(
                "/custom/python",
                PredictionService.resolvePythonExecutable("/custom/python", appDirectory)
        );
    }

    @Test
    void usesProjectVirtualEnvironmentWhenAvailable() throws IOException {
        Path appDirectory = Files.createTempDirectory("digital-twin-app");
        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        Path python = appDirectory.resolve(".venv").resolve(
                windows ? Path.of("Scripts", "python.exe") : Path.of("bin", "python")
        );
        Files.createDirectories(python.getParent());
        Files.createFile(python);
        python.toFile().setExecutable(true);

        assertEquals(
                python.toAbsolutePath().toString(),
                PredictionService.resolvePythonExecutable(null, appDirectory)
        );
    }

    @Test
    void fallsBackToPythonWhenNoVirtualEnvironmentIsAvailable() throws IOException {
        Path appDirectory = Files.createTempDirectory("digital-twin-app");

        assertEquals("python", PredictionService.resolvePythonExecutable(null, appDirectory));
    }
}
