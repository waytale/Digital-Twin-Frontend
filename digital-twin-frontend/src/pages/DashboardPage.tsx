import { useEffect, useMemo, useRef, useState } from "react";
import LoadPreviewChart from "../components/load-scenarios/LoadPreviewChart";
import LoadProfileForm from "../components/load-scenarios/LoadProfileForm";
import TimeSeriesChart, { type TimeSeries } from "../components/load-scenarios/TimeSeriesChart";
import VmCard from "../components/virtual-machines/VmCard";
import {
    getSimulatorJson,
    getDummyGenerationStatus,
    getExperiment,
    getExperimentResults,
    getSimulationRun,
    listSimulationRunsForExperiment,
    listExperiments,
    deleteExperiment,
    saveConfiguration,
    saveExperiment,
    sendResultToDummyApp,
    startFutureBehaviour,
    startDummyGeneration as startDummyGenerationApi,
    stopDummyGeneration as stopDummyGenerationApi,
    startPrediction,
} from "../api/simulatorApi";
import type {
    PredictionConfig,
    SimulationResult,
} from "../api/simulatorApi";
import type { ExperimentPayload, ExperimentRecord } from "../api/simulatorApi";
import { useLanguage } from "../language/LanguageContext";
import type {
    LoadProfile,
    NetworkProfile,
    PreviewPoint,
    VirtualMachine,
} from "../types/dashboard";

type GenerationStatus =
    | "IDLE"
    | "RUNNING"
    | "STOPPED"
    | "COMPLETED"
    | "FAILED";

type AppPage = "dashboard" | "setup" | "simulation";

type SimulationRun = {
    id: string;
    startedAt: string;
    type: string;
    status: string;
    result?: SimulationResult;
    errorMessage?: string;
};

type LoadedExperimentConfiguration = {
    experimentId: string;
    virtualMachines: VirtualMachine[];
    profiles: LoadProfile[];
    predictionConfig: PredictionConfig;
    simulationConfiguration: ExperimentPayload["simulationConfiguration"];
    scenarioDurationSeconds: number;
};

const createVirtualMachine = (
    index: number
): VirtualMachine => ({
    id: `vm-${index + 1}`,
    name: `Virtual Machine ${index + 1}`,
    cpuCores: 4,
    memoryMb: 8192,
    computeCapacity: 1000,
    loadProfileId: "profile-1",
    seed: index + 1,
    networkProfile: {
        bandwidthKbps: 1000,
        latencyMs: 20,
        packetLossPercent: 0,
        requestRatePerSecond: 1,
    },
});
const defaultProfile: LoadProfile = {
    id: "profile-1",
    name: "Default profile",
    description: "",
    type: "CONSTANT",
    durationSeconds: 60,
    samplingSeconds: 5,
    startLoad: 50,
    endLoad: 50,
    spikeCount: 1,
    spikeDurationSeconds: 5,
    spikeIntensity: 100,
    spikeStartSeconds: [15],
    randomness: 20,
    randomMinLoad: 20,
    randomMaxLoad: 80,
    randomSeed: 1,
};


function DashboardPage() {
    const { t } = useLanguage();

    const [activePage, setActivePage] = useState<AppPage>("dashboard");
    const navigateToPage = (page: AppPage) => {
        setActivePage(page);
        window.scrollTo({ top: 0, behavior: "smooth" });
    };
    const [showJson, setShowJson] = useState(false);
    const [jsonPreviewPosition, setJsonPreviewPosition] = useState({
        x: 32,
        y: 100,
    });
    const jsonPreviewDragRef = useRef<{
        pointerX: number;
        pointerY: number;
        left: number;
        top: number;
    } | null>(null);
    const [scenarioDurationSeconds, setScenarioDurationSeconds] = useState(60);
    const [generatedSamples, setGeneratedSamples] = useState<Record<string, PreviewPoint[]>>({});
    const [scalingRecommendations, setScalingRecommendations] = useState<
        Array<{
            vmName: string;
            action: string;
            recommendedLaunchAtSeconds: number;
            predictedLoad: number;
            recommendedVmCount: number;
            reason: string;
        }>
    >([]);

    const [virtualMachines, setVirtualMachines] =
        useState<VirtualMachine[]>([
            createVirtualMachine(0),
        ]);

    const [profiles, setProfiles] = useState<LoadProfile[]>([
        defaultProfile,
    ]);

    const [selectedProfileId, setSelectedProfileId] =
        useState(defaultProfile.id);

    const [backendMessage, setBackendMessage] =
        useState("");

    const [backendError, setBackendError] =
        useState("");

    const [backendLoading, setBackendLoading] =
        useState(false);
    const [predictionConfig, setPredictionConfig] =
        useState<PredictionConfig>({
            basedOnLast: 1,
            predictionLength: 1,
            modelType: "linear_regression",
            threshold: 0.8,
            featureName: "CPU",
        });
    const predictionModels = [
        "linear_regression",
        "arima",
        "random_forest",
    ];
    const [selectedPredictionModels, setSelectedPredictionModels] =
        useState<string[]>(["linear_regression"]);
    const [simulationConfiguration, setSimulationConfiguration] =
        useState<ExperimentPayload["simulationConfiguration"]>({
            baselineEnabled: true,
            predictionWithoutScalingEnabled: true,
            predictionWithScalingEnabled: true,
            physicalMachineCount: 1,
        });

    const [simulationResult, setSimulationResult] =
        useState<SimulationResult | null>(null);
    const [predictionSeriesByModel, setPredictionSeriesByModel] =
        useState<Record<string, Record<string, number[]>>>({});
    const [selectedVmName, setSelectedVmName] = useState("");

    const [dummyMessage, setDummyMessage] = useState("");

    const [dummyError, setDummyError] = useState("");

    const [generationStatus, setGenerationStatus] =
        useState<GenerationStatus>("IDLE");
    const [generationProgress, setGenerationProgress] = useState(0);
    const [generatedMessageCount, setGeneratedMessageCount] =
        useState(0);
    const [transmittedMessageCount, setTransmittedMessageCount] =
        useState(0);
    const [generationError, setGenerationError] = useState("");
    const [simulationRuns, setSimulationRuns] = useState<
        SimulationRun[]
    >([]);
    const [experiments, setExperiments] = useState<ExperimentRecord[]>([]);
    const [experimentSort, setExperimentSort] = useState<ExperimentSort>({
        key: "date",
        ascending: false,
    });
    const [experimentsLoaded, setExperimentsLoaded] = useState(false);
    const [deletingExperimentId, setDeletingExperimentId] = useState("");
    const [showBackendExperimentPicker, setShowBackendExperimentPicker] =
        useState(false);
    const [backendExperimentPickerLoading, setBackendExperimentPickerLoading] =
        useState(false);
    const [backendExperimentPickerError, setBackendExperimentPickerError] =
        useState("");
    const [currentExperimentId, setCurrentExperimentId] = useState("");
    const [experimentError, setExperimentError] = useState("");
    const [simulationStatusError, setSimulationStatusError] = useState("");
    const generationRunRef = useRef<{
        cancelled: boolean;
        controller: AbortController;
    } | null>(null);

    const loadExperiment = async (
        experimentId: string
    ): Promise<LoadedExperimentConfiguration> => {
        setExperimentError("");
        const experiment = await getExperiment(experimentId);
        const storedRuns = await listSimulationRunsForExperiment(experiment.experimentId);
        const storedResults = await getExperimentResults(experiment.experimentId);
        const loadedProfiles = experiment.loadProfiles.map((profile) => ({
            ...defaultProfile,
            ...profile,
            id: profile.id ?? (profile as LoadProfile & { profileId?: string }).profileId ?? `profile-${Date.now()}`,
            description: profile.description ?? "",
            spikeStartSeconds: profile.spikeStartSeconds ?? [],
            randomMinLoad: profile.randomMinLoad ?? profile.startLoad,
            randomMaxLoad: profile.randomMaxLoad ?? 100,
            randomSeed: profile.randomSeed ?? 1,
        }));
        const loadedVms = experiment.virtualMachines.map((vm, index) => ({
            id: `vm-${index + 1}`,
            name: vm.name,
            cpuCores: vm.cpuCores,
            memoryMb: vm.memoryMb,
            computeCapacity: vm.computeCapacity,
            loadProfileId: vm.loadProfileId,
            seed: vm.seed,
            networkProfile: {
                bandwidthKbps: vm.bandwidthKbps,
                latencyMs: vm.latencyMs,
                packetLossPercent: vm.packetLossPercent,
                requestRatePerSecond: vm.requestRatePerSecond,
            },
        }));
        const loadedConfiguration = {
            experimentId: experiment.experimentId,
            virtualMachines: loadedVms,
            profiles: loadedProfiles,
            predictionConfig: experiment.predictionConfiguration,
            simulationConfiguration: experiment.simulationConfiguration,
            scenarioDurationSeconds: experiment.scenarioDurationSeconds ?? 60,
        };

        setCurrentExperimentId(loadedConfiguration.experimentId);
        setSimulationRuns(storedRuns.map((run) => ({
            id: run.runId,
            startedAt: run.startedAt ?? new Date().toISOString(),
            type: run.simulationType,
            status: run.status,
            result: run.result,
            errorMessage: run.errorMessage,
        })));
        setProfiles(loadedProfiles);
        setSelectedProfileId(loadedProfiles[0]?.id ?? defaultProfile.id);
        setVirtualMachines(loadedVms);
        setPredictionConfig(loadedConfiguration.predictionConfig);
        setSimulationConfiguration(loadedConfiguration.simulationConfiguration);
        setScenarioDurationSeconds(loadedConfiguration.scenarioDurationSeconds);
        setGeneratedSamples(
            storedResults.samples.reduce<Record<string, PreviewPoint[]>>((series, sample) => {
                (series[sample.vmName] ??= []).push({ time: sample.time, load: sample.load });
                return series;
            }, {})
        );
        setPredictionSeriesByModel(
            Object.fromEntries(
                storedResults.predictions.map((item) => [item.modelType, item.prediction])
            )
        );
        setBackendMessage(`Experiment loaded: ${experiment.experimentId}`);
        return loadedConfiguration;
    };

    const loadExperimentSafely = async (experimentId: string) => {
        try {
            await loadExperiment(experimentId);
            navigateToPage("setup");
        } catch (error) {
            setExperimentError(
                error instanceof Error ? error.message : "Failed to load experiment."
            );
        }
    };

    const deleteExperimentSafely = async (
        experimentId: string,
        displayTitle: string
    ) => {
        if (!window.confirm(`Permanently delete "${displayTitle}" and its saved results?`)) {
            return;
        }

        setExperimentError("");
        setDeletingExperimentId(experimentId);
        try {
            await deleteExperiment(experimentId);
            setExperiments((current) =>
                current.filter((experiment) => experiment.experimentId !== experimentId)
            );
            if (currentExperimentId === experimentId) {
                setCurrentExperimentId("");
            }
        } catch (error) {
            setExperimentError(
                error instanceof Error ? error.message : "Failed to delete experiment."
            );
        } finally {
            setDeletingExperimentId("");
        }
    };

    const openBackendExperimentPicker = async () => {
        setShowBackendExperimentPicker(true);
        setBackendExperimentPickerError("");
        setBackendExperimentPickerLoading(true);
        setExperiments([]);

        try {
            const loadedExperiments = await listExperiments();
            setExperiments(loadedExperiments);
            setExperimentsLoaded(true);
        } catch (error) {
            setBackendExperimentPickerError(
                error instanceof Error
                    ? error.message
                    : "Failed to retrieve experiments from the backend."
            );
        } finally {
            setBackendExperimentPickerLoading(false);
        }
    };

    const selectBackendExperiment = async (experimentId: string) => {
        setBackendExperimentPickerError("");
        setBackendExperimentPickerLoading(true);

        try {
            await loadExperiment(experimentId);
            setShowBackendExperimentPicker(false);
            navigateToPage("setup");
        } catch (error) {
            setBackendExperimentPickerError(
                error instanceof Error
                    ? error.message
                    : "Failed to load experiment from the backend."
            );
        } finally {
            setBackendExperimentPickerLoading(false);
        }
    };

    const updateVm = (
        vmId: string,
        field: keyof VirtualMachine,
        value:
            | string
            | number
            | NetworkProfile
    ) => {
        setVirtualMachines((currentVms) =>
            currentVms.map((vm) =>
                vm.id === vmId
                    ? { ...vm, [field]: value }
                    : vm
            )
        );
    };

    const updateVmCount = (value: number) => {
        const nextCount = Math.max(
            1,
            Math.min(20, value)
        );

        setVirtualMachines((currentVms) => {
            if (nextCount > currentVms.length) {
                const additionalVms = Array.from(
                    {
                        length:
                            nextCount - currentVms.length,
                    },
                    (_, index) =>
                        createVirtualMachine(
                            currentVms.length + index
                        )
                );

                return [...currentVms, ...additionalVms];
            }

            return currentVms.slice(0, nextCount);
        });
    };

    const updateProfile = (
        field: keyof LoadProfile,
        value: string | number | number[]
    ) => {
        setProfiles((currentProfiles) =>
            currentProfiles.map((profile) =>
                profile.id === selectedProfileId
                    ? { ...profile, [field]: value }
                    : profile
            )
        );
    };

    const createProfile = () => {
        const newProfile: LoadProfile = {
            ...defaultProfile,
            id: `profile-${Date.now()}`,
            name: `${t("newProfile")} ${
                profiles.length + 1
            }`,
        };

        setProfiles((currentProfiles) => [
            ...currentProfiles,
            newProfile,
        ]);

        setSelectedProfileId(newProfile.id);
    };

    const deleteProfile = () => {
        if (profiles.length <= 1) {
            window.alert(t("minimumProfile"));
            return;
        }

        const remainingProfiles = profiles.filter(
            (profile) => profile.id !== selectedProfileId
        );

        setProfiles(remainingProfiles);
        setSelectedProfileId(remainingProfiles[0].id);
        setVirtualMachines((currentVms) =>
            currentVms.map((vm) =>
                vm.loadProfileId === selectedProfileId
                    ? {
                        ...vm,
                        loadProfileId: remainingProfiles[0].id,
                    }
                    : vm
            )
        );
    };

    const runFutureBehaviour = async (
        configuration: LoadedExperimentConfiguration | undefined = undefined
    ) => {
        setBackendMessage("");
        setBackendError("");
        setBackendLoading(true);

        try {
            const response = await startFutureBehaviour(
                configuration?.virtualMachines ?? virtualMachines,
                configuration?.profiles ?? profiles,
                configuration?.predictionConfig ?? predictionConfig,
                configuration?.simulationConfiguration ?? simulationConfiguration,
                configuration?.experimentId ?? currentExperimentId,
                configuration?.scenarioDurationSeconds ?? scenarioDurationSeconds
            );

            setBackendMessage("Future behavior simulation completed.");
            setScalingRecommendations(response.scalingRecommendations ?? []);
            if (response.simulations) {
                const completedResults = Object.entries(response.simulations)
                    .map(([type, simulation]) => ({
                        id: simulation.runId || `run-${Date.now()}-${type}`,
                        startedAt: new Date().toISOString(),
                        type,
                        status: simulation.status,
                        result: simulation.result,
                        errorMessage: simulation.errorMessage,
                    }));
                setSimulationRuns(completedResults);
                const failed = Object.entries(response.simulations)
                    .filter(([, simulation]) => simulation.status === "FAILED")
                    .map(([type, simulation]) => `${type}: ${simulation.errorMessage ?? "Unknown error"}`);
                if (failed.length > 0) {
                    setBackendError(failed.join("; "));
                }
            }
        } catch (error) {
            setBackendError(
                error instanceof Error
                    ? error.message
                    : "Future behavior simulation failed."
            );
        } finally {
            setBackendLoading(false);
        }
    };

    useEffect(() => {
        const activeRuns = simulationRuns.filter(
            (run) => run.status === "RUNNING" || run.status === "PENDING"
        );
        if (activeRuns.length === 0) {
            return;
        }
        const refresh = async () => {
            try {
                const updates = await Promise.all(
                    activeRuns.map((run) => getSimulationRun(run.id))
                );
                setSimulationRuns((current) =>
                    current.map((run) => {
                        const update = updates.find((item) => item.runId === run.id);
                        return update
                            ? { ...run, status: update.status, result: update.result, errorMessage: update.errorMessage }
                            : run;
                    })
                );
            } catch (error) {
                setSimulationStatusError(
                    error instanceof Error ? error.message : "Failed to retrieve simulation status."
                );
            }
        };
        const interval = window.setInterval(refresh, 1000);
        void refresh();
        return () => window.clearInterval(interval);
    }, [simulationRuns]);

    const sendConfigurationToBackend = async () => {
        setBackendMessage("");
        setBackendError("");
        setBackendLoading(true);

        try {
            const experiment = await saveExperiment(
                virtualMachines,
                profiles,
                predictionConfig,
                simulationConfiguration,
                scenarioDurationSeconds
            );
            setCurrentExperimentId(experiment.experimentId);
            await saveConfiguration(
                virtualMachines,
                profiles,
                predictionConfig,
                undefined,
                simulationConfiguration,
                experiment.experimentId,
                scenarioDurationSeconds
            );

            setBackendMessage(
                `Experiment saved: ${experiment.experimentId ?? "created"}.`
            );
        } catch (error) {
            setBackendError(
                error instanceof Error
                    ? error.message
                    : "A backend error occurred."
            );
        } finally {
            setBackendLoading(false);
        }
    };

    const runPrediction = async () => {
        setBackendMessage("");
        setBackendError("");
        setBackendLoading(true);

        try {
            if (selectedPredictionModels.length === 0) {
                throw new Error("Select at least one prediction model.");
            }

            let experimentId = currentExperimentId;
            if (!experimentId) {
                const experiment = await saveExperiment(
                    virtualMachines,
                    profiles,
                    predictionConfig,
                    simulationConfiguration,
                    scenarioDurationSeconds
                );
                experimentId = experiment.experimentId;
                setCurrentExperimentId(experimentId);
            }

            const responses = await Promise.allSettled(
                selectedPredictionModels.map((modelType) =>
                    startPrediction(
                        virtualMachines,
                        profiles,
                        { ...predictionConfig, modelType },
                        simulationConfiguration,
                        experimentId,
                        scenarioDurationSeconds
                    )
                )
            );
            const successfulResponses = responses.flatMap((response, index) =>
                response.status === "fulfilled"
                    ? [{ modelType: selectedPredictionModels[index], response: response.value }]
                    : []
            );
            const failedResponses = responses.flatMap((response, index) =>
                response.status === "rejected"
                    ? [`${selectedPredictionModels[index]}: ${
                        response.reason instanceof Error
                            ? response.reason.message
                            : "Unknown error"
                    }`]
                    : []
            );

            setSimulationResult(
                successfulResponses.find(({ response }) => response.result)?.response.result ?? null
            );
            setPredictionSeriesByModel((current) => ({
                ...current,
                ...Object.fromEntries(
                    successfulResponses
                        .filter(({ response }) => response.prediction)
                        .map(({ modelType, response }) => [modelType, response.prediction!])
                ),
            }));
            const recommendations = successfulResponses
                .flatMap(({ response }) => response.scalingRecommendations ?? []);
            setScalingRecommendations(recommendations);
            setSimulationRuns((currentRuns) => [
                ...currentRuns,
                ...successfulResponses
                    .filter(({ response }) => response.result)
                    .map(({ modelType, response }) => ({
                        id: `run-${Date.now()}-${modelType}`,
                        startedAt: new Date().toISOString(),
                        type: `prediction (${modelType})`,
                        status: "COMPLETED",
                        result: response.result ?? undefined,
                    })),
            ]);
            setBackendMessage(
                `${successfulResponses.length} model result(s) completed.${
                    failedResponses.length > 0
                        ? ` Failed models: ${failedResponses.join("; ")}`
                        : ""
                }`
            );
            if (failedResponses.length > 0) {
                setBackendError(failedResponses.join("; "));
            }
        } catch (error) {
            setBackendError(
                error instanceof Error
                    ? error.message
                    : "A simulation error occurred."
            );
        } finally {
            setBackendLoading(false);
        }
    };

    const stopDummyGeneration = () => {
        const generationRun = generationRunRef.current;

        if (!generationRun) {
            return;
        }

        generationRun.cancelled = true;
        generationRun.controller.abort();
        generationRunRef.current = null;
        stopDummyGenerationApi()
            .then((status) => {
                setGenerationProgress(status.progressPercent);
                setGeneratedMessageCount(status.generatedMessages);
                setTransmittedMessageCount(status.transmittedMessages);
                setGenerationStatus("STOPPED");
            })
            .catch((error: unknown) => setGenerationError(
                error instanceof Error ? error.message : "Failed to stop data generation."
            ));
    };

    const startDummyGeneration = async () => {
        if (
            generationStatus === "RUNNING" ||
            !selectedProfile
        ) {
            return;
        }

        const generationRun = {
            cancelled: false,
            controller: new AbortController(),
        };

        generationRunRef.current = generationRun;
        setGenerationStatus("RUNNING");
        setGenerationProgress(0);
        setGeneratedMessageCount(0);
        setTransmittedMessageCount(0);
        setGenerationError("");

        try {
            let experimentId = currentExperimentId;
            if (!experimentId) {
                const experiment = await saveExperiment(
                    virtualMachines,
                    profiles,
                    predictionConfig,
                    simulationConfiguration,
                    scenarioDurationSeconds
                );
                experimentId = experiment.experimentId;
                setCurrentExperimentId(experimentId);
            }
            await startDummyGenerationApi(
                virtualMachines,
                profiles,
                predictionConfig,
                simulationConfiguration,
                experimentId,
                scenarioDurationSeconds,
                generationRun.controller.signal
            );
            while (!generationRun.cancelled) {
                const status = await getDummyGenerationStatus();
                setGenerationProgress(status.progressPercent);
                setGeneratedMessageCount(status.generatedMessages);
                setTransmittedMessageCount(status.transmittedMessages);
                if (!status.running) {
                    setGenerationStatus(
                        status.status === "FAILED" ? "FAILED" : "COMPLETED"
                    );
                    if (status.error) {
                        setGenerationError(status.error);
                    }
                    break;
                }
                await new Promise<void>((resolve) =>
                    window.setTimeout(resolve, 500)
                );
            }
        } catch (error) {
            if (!generationRun.cancelled) {
                setGenerationError(
                    error instanceof Error
                        ? error.message
                        : "Data generation failed."
                );
                setGenerationStatus("FAILED");
            }
        } finally {
            if (generationRunRef.current === generationRun) {
                generationRunRef.current = null;
            }
        }
    };

    useEffect(() => {
        listExperiments()
            .then((loadedExperiments) => {
                setExperiments(loadedExperiments);
                setExperimentsLoaded(true);
            })
            .catch((error: unknown) => {
                setExperimentError(
                    error instanceof Error
                        ? error.message
                        : "Failed to load previous experiments."
                );
                setExperimentsLoaded(true);
            });
    }, []);

    useEffect(() => {
        return () => {
            const generationRun = generationRunRef.current;

            if (generationRun) {
                generationRun.cancelled = true;
                generationRun.controller.abort();
            }
        };
    }, []);

    const sendResultToDummy = async () => {
        if (!simulationResult) {
            return;
        }

        setDummyMessage("");
        setDummyError("");

        try {
            await sendResultToDummyApp(simulationResult);
            setDummyMessage("Result sent to dummy app.");
        } catch (error) {
            setDummyError(
                error instanceof Error
                    ? error.message
                    : "A dummy app error occurred."
            );
        }
    };

    const downloadJson = () => {
        const json = getSimulatorJson(
            virtualMachines,
            profiles,
            "UPDATE",
            predictionConfig,
            scenarioDurationSeconds
        );
        const baseConfiguration = JSON.parse(json) as Record<string, unknown>;

        const exportPayload = {
            configuration: {
                ...baseConfiguration,
                simulationConfiguration,
                experimentId: currentExperimentId || undefined,
            },
            predictionConfiguration: predictionConfig,
            generatedSeries,
            generatedSamples,
            predictionSeriesByModel,
            simulationRuns,
            scalingRecommendations,
        };
        const blob = new Blob([JSON.stringify(exportPayload, null, 2)], {
            type: "application/json",
        });

        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");

        link.href = url;
        link.download = "digital-twin-configuration.json";
        link.click();

        URL.revokeObjectURL(url);
    };

    const downloadCsv = () => {
        const rows = [["VM", "Time (s)", "Load (%)", "Source"]];
        Object.entries(
            Object.keys(generatedSamples).length > 0 ? generatedSamples : generatedSeries
        ).forEach(([vmName, points]) => {
            points.forEach((point) => rows.push([vmName, String(point.time), point.load.toFixed(3), "generated"]));
        });
        Object.entries(predictionSeriesByModel).forEach(([model, values]) => {
            Object.entries(values).forEach(([vmName, loads]) => {
                loads.forEach((load, index) => rows.push([vmName, String(index * 5), load.toFixed(3), model]));
            });
        });
        rows.push([]);
        rows.push(["Simulation type", "Metric", "Value", "Unit"]);
        simulationRuns.forEach((run) => {
            if (!run.result) {
                rows.push([run.type, "Status", run.status, ""]);
                if (run.errorMessage) {
                    rows.push([run.type, "Error", run.errorMessage, ""]);
                }
                return;
            }
            rows.push([run.type, "Status", run.status, ""]);
            rows.push([run.type, "Runtime", String(run.result.runtimeMs), "ms"]);
            rows.push([run.type, "IoT cost", String(run.result.totalIotCostUsd), "USD"]);
            rows.push([run.type, "Energy consumption", String(run.result.totalEnergyConsumptionKwh), "kWh"]);
            rows.push([run.type, "Moved data", String(run.result.totalMovedDataMb), "MB"]);
            rows.push([run.type, "Simulated tasks", String(run.result.totalVmTasksSimulated), "tasks"]);
            rows.push([run.type, "Average task completion time", String(run.result.averageTaskCompletionTimeMs ?? ""), "ms"]);
            rows.push([run.type, "95th percentile", String(run.result.taskCompletionTimeP95Ms ?? ""), "ms"]);
            rows.push([run.type, "Overdue task count", String(run.result.overdueTaskCount ?? ""), "tasks"]);
            rows.push([run.type, "Overdue task rate", String((run.result.overdueTaskRate ?? 0) * 100), "%"]);
            Object.entries(run.result.taskCompletionTimeDistributionMs ?? {}).forEach(
                ([bucket, count]) => rows.push([
                    run.type, `Completion time ${bucket} ms`, String(count), "tasks"
                ])
            );
        });
        const csv = rows.map((row) => row.map((value) => `"${value.replaceAll('"', '""')}"`).join(",")).join("\n");
        const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
        const link = document.createElement("a");
        link.href = url;
        link.download = "digital-twin-simulation-results.csv";
        link.click();
        URL.revokeObjectURL(url);
    };

    const selectedProfile =
        profiles.find(
            (profile) => profile.id === selectedProfileId
        ) ?? profiles[0];

    const generatedSeries = useMemo<Record<string, PreviewPoint[]>>(
        () =>
            Object.fromEntries(
                virtualMachines.map((vm) => {
                    const profile = profiles.find(
                        (candidate) => candidate.id === vm.loadProfileId
                    ) ?? profiles[0];
                    if (!profile) {
                        return [vm.name, []];
                    }
                    const pointCount = Math.max(
                        2,
                        Math.floor(scenarioDurationSeconds / profile.samplingSeconds) + 1
                    );
                    const points = Array.from({ length: pointCount }, (_, index) => {
                        const progress = index / Math.max(1, pointCount - 1);
                        let load = profile.startLoad;
                        if (profile.type === "RAMP_UP") {
                            load = profile.startLoad + (profile.endLoad - profile.startLoad) * progress;
                        } else if (profile.type === "RAMP_DOWN") {
                            load = profile.endLoad + (profile.startLoad - profile.endLoad) * progress;
                        } else if (profile.type === "SPIKE") {
                            const second = index * profile.samplingSeconds;
                            const starts = profile.spikeStartSeconds.length > 0
                                ? profile.spikeStartSeconds
                                : Array.from(
                                    { length: Math.max(1, profile.spikeCount) },
                                    (_, spikeIndex) => spikeIndex * scenarioDurationSeconds / Math.max(1, profile.spikeCount)
                                );
                            load = starts.some((start) =>
                                second >= start && second < start + profile.spikeDurationSeconds
                            ) ? profile.spikeIntensity : profile.startLoad;
                        } else if (profile.type === "RANDOM") {
                            const seed = (profile.randomSeed + index) * 1664525 + 1013904223;
                            const normalized = (seed % 4294967296) / 4294967296;
                            load = profile.randomMinLoad
                                + normalized * (profile.randomMaxLoad - profile.randomMinLoad)
                                + (normalized - 0.5) * 2 * profile.randomness;
                        }
                        return {
                            time: index * profile.samplingSeconds,
                            load: Math.max(0, Math.min(100, load)),
                        };
                    });
                    return [vm.name, points];
                })
            ),
        [profiles, scenarioDurationSeconds, virtualMachines]
    );

    const activeVmName = selectedVmName || virtualMachines[0]?.name || "";
    const selectedVmGeneratedPoints = generatedSamples[activeVmName] ?? [];
    const activeVmProfile = profiles.find((profile) =>
        profile.id === virtualMachines.find((vm) =>
            vm.name === activeVmName
        )?.loadProfileId
    );
    const predictionIntervalSeconds = activeVmProfile?.samplingSeconds ?? 60;
    const activeVmPredictionSeries = Object.entries(predictionSeriesByModel)
        .map(([model, values]) => ({
            model: model.replaceAll("_", " "),
            values: values[activeVmName] ?? [],
        }))
        .filter((series) => series.values.length > 0);
    const predictionPointCount = Math.max(
        0,
        ...activeVmPredictionSeries.map((series) => series.values.length)
    );
    const resultSeries: TimeSeries[] = [
        ...(selectedVmGeneratedPoints.length > 0
            ? [{
                name: "Generated load",
                color: "#38bdf8",
                points: selectedVmGeneratedPoints,
            }]
            : []),
        ...activeVmPredictionSeries.map(({ model, values }, index) => ({
            name: `Prediction (${model})`,
            color: ["#f97316", "#a78bfa", "#22c55e"][index % 3],
            points: values.map((load, pointIndex) => ({
                time: (selectedVmGeneratedPoints.at(-1)?.time ?? 0)
                    + ((pointIndex + 1) * predictionIntervalSeconds),
                load: Math.max(0, Math.min(100, load)),
            })),
        })),
    ];

    const previewPoints = useMemo<PreviewPoint[]>(
        () => {
            if (!selectedProfile) {
                return [];
            }

            const pointCount = Math.max(
                2,
                Math.floor(
                scenarioDurationSeconds /
                    selectedProfile.samplingSeconds
                ) + 1
            );

            return Array.from(
                { length: pointCount },
                (_, index) => {
                    const progress =
                        index / Math.max(1, pointCount - 1);

                    let load: number;

                    switch (selectedProfile.type) {
                        case "RAMP_UP":
                            load =
                                selectedProfile.startLoad +
                                (selectedProfile.endLoad -
                                    selectedProfile.startLoad) *
                                progress;
                            break;

                        case "RAMP_DOWN":
                            load =
                                selectedProfile.endLoad +
                                (selectedProfile.startLoad -
                                    selectedProfile.endLoad) *
                                progress;
                            break;

                        case "SPIKE": {
                            const starts = selectedProfile.spikeStartSeconds.length > 0
                                ? selectedProfile.spikeStartSeconds
                                : Array.from(
                                    { length: Math.max(1, selectedProfile.spikeCount) },
                                    (_, spikeIndex) =>
                                        (spikeIndex * scenarioDurationSeconds)
                                        / Math.max(1, selectedProfile.spikeCount)
                                );
                            const currentSecond =
                                progress * scenarioDurationSeconds;
                            const isSpikeActive = starts.some(
                                (start) =>
                                    currentSecond >= start &&
                                    currentSecond < start + selectedProfile.spikeDurationSeconds
                            );
                            load = isSpikeActive
                                ? selectedProfile.spikeIntensity
                                : selectedProfile.startLoad;

                            break;
                        }

                        case "RANDOM": {
                            let seed = selectedProfile.randomSeed + index;
                            seed = (seed * 1664525 + 1013904223) % 4294967296;
                            const normalized = seed / 4294967296;
                            const baseLoad =
                                selectedProfile.randomMinLoad +
                                normalized *
                                (selectedProfile.randomMaxLoad -
                                    selectedProfile.randomMinLoad);
                            const variation =
                                (normalized - 0.5) * 2 * selectedProfile.randomness;
                            load = baseLoad + variation;

                            break;
                        }

                        case "CONSTANT":
                        default:
                            load = selectedProfile.startLoad;
                            break;
                    }

                    return {
                        time:
                            index * selectedProfile.samplingSeconds,
                        load: Math.max(
                            0,
                            Math.min(100, load)
                        ),
                    };
                }
            );
        },
        [scenarioDurationSeconds, selectedProfile]
    );

    const experimentPickerItems = experiments.map((experiment) => {
        const profileNames = Array.from(
            new Set(
                experiment.loadProfiles
                    .map((profile) => profile.name.trim())
                    .filter(Boolean)
            )
        );
        const profileDescriptions = Array.from(
            new Set(
                experiment.loadProfiles
                    .map((profile) => profile.description?.trim() ?? "")
                    .filter(Boolean)
            )
        );
        const savedDisplayName = experiment.displayName?.trim() ?? "";

        return {
            experiment,
            profileNames,
            profileDescription: profileDescriptions.join(" · "),
            hasSavedDisplayName: Boolean(savedDisplayName),
            title: savedDisplayName || (profileNames.length > 0
                ? profileNames.join(", ")
                : experiment.experimentId),
        };
    });
    const experimentTitleCounts = new Map<string, number>();
    experimentPickerItems.forEach(({ hasSavedDisplayName, title }) => {
        if (!hasSavedDisplayName) {
            experimentTitleCounts.set(title, (experimentTitleCounts.get(title) ?? 0) + 1);
        }
    });
    const experimentTitleIndexes = new Map<string, number>();
    const experimentItems = experimentPickerItems.map((item) => {
        if (item.hasSavedDisplayName) {
            return { ...item, displayTitle: item.title };
        }

        const titleIndex = (experimentTitleIndexes.get(item.title) ?? 0) + 1;
        experimentTitleIndexes.set(item.title, titleIndex);
        return {
            ...item,
            displayTitle: (experimentTitleCounts.get(item.title) ?? 0) > 1
                ? `${item.title} ${titleIndex}`
                : item.title,
        };
    });
    const sortedExperimentItems = [...experimentItems].sort((first, second) => {
        const byName = first.displayTitle.localeCompare(
            second.displayTitle, "hu", { numeric: true, sensitivity: "base" }
        );
        const byDate = Date.parse(first.experiment.createdAt)
            - Date.parse(second.experiment.createdAt);
        const order = experimentSort.key === "name" ? byName || byDate : byDate || byName;
        return experimentSort.ascending ? order : -order;
    });
    const toggleExperimentSort = (key: ExperimentSort["key"]) => {
        setExperimentSort((current) => current.key === key
            ? { key, ascending: !current.ascending }
            // Új oszlopnál: név A-Z, dátum a legújabbal kezdve
            : { key, ascending: key === "name" });
    };
    const experimentAriaSort = (key: ExperimentSort["key"]) =>
        experimentSort.key !== key
            ? "none"
            : experimentSort.ascending ? "ascending" : "descending";
    const experimentSortIndicator = (key: ExperimentSort["key"]) =>
        experimentSort.key !== key ? "↕" : experimentSort.ascending ? "▲" : "▼";

    return (
        <main className="dashboard-page">
            <header className="topbar">
                <div>
                    <div className="eyebrow">
                        {t("digitalTwinPlatform")}
                    </div>

                    <h1>
                        {activePage === "dashboard"
                            ? "Dashboard"
                            : activePage === "setup"
                                ? "Experiment Setup"
                                : "Simulation & Results"}
                    </h1>

                    <p>
                        {activePage === "dashboard"
                            ? "Monitor your experiments and continue where you left off."
                            : activePage === "setup"
                                ? "Configure virtual machines, load profiles, and simulation settings."
                                : "Run simulations, generate data, and review results."}
                    </p>
                </div>

                <div className="header-actions">
                    <div className="backend-status">
                        <span className="status-dot" />
                        {t("frontendPrototype")}
                    </div>
                </div>
            </header>

            <nav className="page-nav" aria-label="Main navigation">
                {([
                    ["dashboard", "Dashboard"],
                    ["setup", "Experiment Setup"],
                    ["simulation", "Simulation & Results"],
                ] as const).map(([page, label]) => (
                    <button
                        key={page}
                        type="button"
                        className={`page-nav-button${activePage === page ? " active" : ""}`}
                        aria-current={activePage === page ? "page" : undefined}
                        onClick={() => navigateToPage(page)}
                    >
                        {label}
                    </button>
                ))}
            </nav>

            {activePage === "dashboard" && (
                <section className="dashboard-section dashboard-overview">
                    <div className="section-label">WORKSPACE OVERVIEW</div>
                    <div className="overview-grid">
                        <div className="overview-card">
                            <span>Virtual Machines</span>
                            <strong>{virtualMachines.length}</strong>
                        </div>
                        <div className="overview-card">
                            <span>Load Profiles</span>
                            <strong>{profiles.length}</strong>
                        </div>
                        <div className="overview-card">
                            <span>Completed Runs</span>
                            <strong>
                                {simulationRuns.filter((run) => run.status === "COMPLETED").length}
                            </strong>
                        </div>
                    </div>
                    <div className="overview-actions">
                        <button
                            type="button"
                            className="button primary"
                            onClick={() => navigateToPage("setup")}
                        >
                            Configure Experiment
                        </button>
                        <button
                            type="button"
                            className="button secondary"
                            onClick={() => navigateToPage("simulation")}
                        >
                            Open Simulation
                        </button>
                    </div>
                </section>
            )}

            {activePage === "dashboard" && (
                <section className="dashboard-section">
                <div className="section-label">EXPERIMENT HISTORY</div>
                <div className="section-heading">
                    <h2>Previous Experiments</h2>
                </div>
                {experimentError && (
                    <p className="backend-error">{experimentError}</p>
                )}
                {simulationStatusError && (
                    <p className="backend-error">{simulationStatusError}</p>
                )}
                {experiments.length > 0 && (
                    <div className="comparison-table-wrapper">
                        <table className="comparison-table">
                            <thead>
                                <tr>
                                    <th aria-sort={experimentAriaSort("name")}>
                                        <button
                                            type="button"
                                            className="sort-button"
                                            onClick={() => toggleExperimentSort("name")}
                                        >
                                            Profile / ID
                                            <span aria-hidden="true">
                                                {experimentSortIndicator("name")}
                                            </span>
                                        </button>
                                    </th>
                                    <th>Status</th>
                                    <th aria-sort={experimentAriaSort("date")}>
                                        <button
                                            type="button"
                                            className="sort-button"
                                            onClick={() => toggleExperimentSort("date")}
                                        >
                                            Created
                                            <span aria-hidden="true">
                                                {experimentSortIndicator("date")}
                                            </span>
                                        </button>
                                    </th>
                                    <th>VMs</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                {sortedExperimentItems.map(
                                    ({ experiment, displayTitle, profileDescription }) => (
                                        <tr key={experiment.experimentId}>
                                            <td className="experiment-history-name">
                                                <strong>{displayTitle}</strong>
                                                {profileDescription && (
                                                    <span className="experiment-history-description">
                                                        {profileDescription}
                                                    </span>
                                                )}
                                                <small>{experiment.experimentId}</small>
                                            </td>
                                            <td>{experiment.status}</td>
                                            <td>{experiment.createdAt}</td>
                                            <td>{experiment.virtualMachines.length}</td>
                                            <td>
                                                <button
                                                    type="button"
                                                    className="button secondary"
                                                    onClick={() =>
                                                        void loadExperimentSafely(
                                                            experiment.experimentId
                                                        )
                                                    }
                                                >
                                                    Load
                                                </button>
                                                <button
                                                    type="button"
                                                    className="button primary"
                                                    onClick={() => {
                                                        navigateToPage("simulation");
                                                        void loadExperiment(experiment.experimentId)
                                                            .then(runFutureBehaviour)
                                                            .catch((error: unknown) => {
                                                                setExperimentError(
                                                                    error instanceof Error
                                                                        ? error.message
                                                                        : "Failed to load experiment."
                                                                );
                                                            });
                                                    }}
                                                    disabled={backendLoading}
                                                >
                                                    Rerun
                                                </button>
                                                <button
                                                    type="button"
                                                    className="button danger"
                                                    disabled={Boolean(deletingExperimentId)}
                                                    title="Delete this experiment and its saved results."
                                                    onClick={() =>
                                                        void deleteExperimentSafely(
                                                            experiment.experimentId,
                                                            displayTitle
                                                        )
                                                    }
                                                >
                                                    {deletingExperimentId
                                                        === experiment.experimentId
                                                        ? "Deleting..."
                                                        : "Delete"}
                                                </button>
                                            </td>
                                        </tr>
                                    )
                                )}
                            </tbody>
                        </table>
                    </div>
                )}
                {!experimentsLoaded && (
                    <p className="generation-help">Loading experiments...</p>
                )}
                {experimentsLoaded && !experimentError && experiments.length === 0 && (
                    <p className="generation-help">No saved experiments yet.</p>
                )}
                </section>
            )}

            {activePage === "setup" && (
                <section className="dashboard-section">
                <div className="section-label">
                    {t("experimentSetup")}
                </div>

                <div className="section-heading">
                    <h2>{t("virtualMachines")}</h2>

                    <label className="vm-count-control">
                        {t("vmCount")}

                        <input
                            type="number"
                            min="1"
                            max="20"
                            value={virtualMachines.length}
                            onChange={(event) =>
                                updateVmCount(
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>
                </div>

                <div className="vm-grid">
                    {virtualMachines.map((vm) => (
                        <VmCard
                            key={vm.id}
                            vm={vm}
                            profiles={profiles}
                            onUpdate={updateVm}
                        />
                    ))}
                </div>
                </section>
            )}

            {activePage !== "dashboard" && (
            <section className="dashboard-section">
                {activePage === "setup" && (
                <div className="section-label">
                    {t("loadConfiguration")}
                </div>
                )}

                {activePage === "setup" && (
                <>
                <div className="section-heading">
                    <h2>{t("profiles")}</h2>
                </div>

                    <div className="profile-toolbar">
                    <div className="profile-main-actions">
                        <button
                            type="button"
                            className="button primary"
                            onClick={createProfile}
                        >
                            {t("newProfile")}
                        </button>

                        <button
                            type="button"
                            className="button secondary"
                            onClick={() => void openBackendExperimentPicker()}
                            disabled={backendExperimentPickerLoading}
                        >
                            {t("load")}
                        </button>

                        <button
                            type="button"
                            className="button secondary"
                            onClick={sendConfigurationToBackend}
                            disabled={backendLoading}
                        >
                            {t("save")}
                        </button>

                        {selectedProfile && (
                            <button
                                type="button"
                                className="button danger"
                                onClick={deleteProfile}
                            >
                                {t("deleteProfile")}
                            </button>
                        )}
                    </div>

                </div>
                </>
                )}

                {activePage === "simulation" && (
                    <>
                        <div className="section-label">SIMULATION CONTROL</div>
                        <div className="section-heading simulation-actions">
                            <h2>Run a Simulation</h2>
                            <div className="section-actions">
                                <button
                                    type="button"
                                    className="button primary"
                                    onClick={runPrediction}
                                    disabled={backendLoading}
                                >
                                    {backendLoading ? "Processing..." : "Run Prediction"}
                                </button>
                                <button
                                    type="button"
                                    className="button secondary"
                                    onClick={() => void runFutureBehaviour()}
                                    disabled={backendLoading}
                                >
                                    Run Future Behavior
                                </button>
                            </div>
                        </div>
                    </>
                )}

                {activePage === "setup" && (
                <>
                <div className="form-grid three-columns">
                    <label>
                        Scenario duration (seconds)
                        <input
                            type="number"
                            min="1"
                            value={scenarioDurationSeconds}
                            onChange={(event) =>
                                setScenarioDurationSeconds(
                                    Math.max(1, Number(event.target.value))
                                )
                            }
                        />
                    </label>
                    <label>
                        Based on last (minutes)
                        <input
                            type="number"
                            min="1"
                            value={predictionConfig.basedOnLast}
                            onChange={(event) =>
                                setPredictionConfig((current) => ({
                                    ...current,
                                    basedOnLast: Number(event.target.value),
                                }))
                            }
                        />
                    </label>

                    <label>
                        Prediction length (minutes)
                        <input
                            type="number"
                            min="1"
                            value={predictionConfig.predictionLength}
                            onChange={(event) =>
                                setPredictionConfig((current) => ({
                                    ...current,
                                    predictionLength: Number(event.target.value),
                                }))
                            }
                        />
                    </label>

                    <label>
                        Model type
                        <div className="model-options">
                            {predictionModels.map((model) => (
                                <label key={model} className="model-option">
                                    <input
                                        type="radio"
                                        name="prediction-model-type"
                                        checked={selectedPredictionModels[0] === model}
                                        onChange={(event) => {
                                            if (event.target.checked) {
                                                setSelectedPredictionModels([model]);
                                                setPredictionConfig((current) => ({
                                                    ...current,
                                                    modelType: model,
                                                }));
                                            }
                                        }}
                                    />
                                    {model}
                                </label>
                            ))}
                        </div>
                    </label>

                    <label>
                        Scaling threshold
                        <input
                            type="number"
                            min="0"
                            max="1"
                            step="0.01"
                            value={predictionConfig.threshold}
                            onChange={(event) =>
                                setPredictionConfig((current) => ({
                                    ...current,
                                    threshold: Number(event.target.value),
                                }))
                            }
                        />
                    </label>
                </div>

                <div className="form-grid three-columns">
                    <label>
                        Baseline
                        <input
                            type="checkbox"
                            checked={simulationConfiguration.baselineEnabled}
                            onChange={(event) =>
                                setSimulationConfiguration((current) => ({
                                    ...current,
                                    baselineEnabled: event.target.checked,
                                }))
                            }
                        />
                    </label>
                    <label>
                        Prediction without scaling
                        <input
                            type="checkbox"
                            checked={simulationConfiguration.predictionWithoutScalingEnabled}
                            onChange={(event) =>
                                setSimulationConfiguration((current) => ({
                                    ...current,
                                    predictionWithoutScalingEnabled: event.target.checked,
                                }))
                            }
                        />
                    </label>
                    <label>
                        Prediction with scaling
                        <input
                            type="checkbox"
                            checked={simulationConfiguration.predictionWithScalingEnabled}
                            onChange={(event) =>
                                setSimulationConfiguration((current) => ({
                                    ...current,
                                    predictionWithScalingEnabled: event.target.checked,
                                }))
                            }
                        />
                    </label>
                    <label>
                        Physical machines
                        <input
                            type="number"
                            min="1"
                            value={simulationConfiguration.physicalMachineCount}
                            onChange={(event) =>
                                setSimulationConfiguration((current) => ({
                                    ...current,
                                    physicalMachineCount: Math.max(1, Number(event.target.value)),
                                }))
                            }
                        />
                    </label>
                </div>

                {showJson && (
                    <section
                        className="json-preview-window"
                        role="dialog"
                        aria-label="JSON preview"
                        style={{
                            left: jsonPreviewPosition.x,
                            top: jsonPreviewPosition.y,
                        }}
                    >
                        <div className="json-preview-window-header">
                            <h3
                                className="json-preview-drag-handle"
                                onPointerDown={(event) => {
                                    event.currentTarget.setPointerCapture(
                                        event.pointerId
                                    );
                                    jsonPreviewDragRef.current = {
                                        pointerX: event.clientX,
                                        pointerY: event.clientY,
                                        left: jsonPreviewPosition.x,
                                        top: jsonPreviewPosition.y,
                                    };
                                }}
                                onPointerMove={(event) => {
                                    const drag = jsonPreviewDragRef.current;
                                    if (!drag) return;

                                    const maxLeft = Math.max(
                                        8,
                                        window.innerWidth -
                                            Math.min(520, window.innerWidth - 32) -
                                            8
                                    );
                                    const maxTop = Math.max(
                                        8,
                                        window.innerHeight - 80
                                    );

                                    setJsonPreviewPosition({
                                        x: Math.max(
                                            8,
                                            Math.min(
                                                maxLeft,
                                                drag.left +
                                                    event.clientX -
                                                    drag.pointerX
                                            )
                                        ),
                                        y: Math.max(
                                            8,
                                            Math.min(
                                                maxTop,
                                                drag.top +
                                                    event.clientY -
                                                    drag.pointerY
                                            )
                                        ),
                                    });
                                }}
                                onPointerUp={() => {
                                    jsonPreviewDragRef.current = null;
                                }}
                                onPointerCancel={() => {
                                    jsonPreviewDragRef.current = null;
                                }}
                            >
                                JSON Preview
                            </h3>
                            <button
                                type="button"
                                className="chart-close-button"
                                aria-label="Close JSON preview"
                                onClick={() => setShowJson(false)}
                            >
                                ×
                            </button>
                        </div>
                        <pre className="json-preview-window-content">
                            {getSimulatorJson(
                                virtualMachines,
                                profiles,
                                "UPDATE",
                                predictionConfig,
                                scenarioDurationSeconds
                            )}
                        </pre>
                    </section>
                )}
                </>
                )}
                {showBackendExperimentPicker && (
                    <div
                        className="chart-modal-backdrop"
                        onMouseDown={(event) => {
                            if (event.target === event.currentTarget) {
                                setShowBackendExperimentPicker(false);
                            }
                        }}
                    >
                        <section
                            className="chart-modal experiment-picker-modal"
                            role="dialog"
                            aria-modal="true"
                            aria-labelledby="experiment-picker-title"
                        >
                            <div className="chart-modal-header">
                                <div>
                                    <h3 id="experiment-picker-title">
                                        Select a saved backend experiment
                                    </h3>
                                    <p className="generation-help">
                                        Choose an experiment to load its configuration.
                                    </p>
                                </div>
                                <button
                                    type="button"
                                    className="chart-close-button"
                                    aria-label="Close experiment picker"
                                    onClick={() =>
                                        setShowBackendExperimentPicker(false)
                                    }
                                >
                                    ×
                                </button>
                            </div>

                            {backendExperimentPickerLoading && (
                                <p className="generation-help">
                                    Loading experiments...
                                </p>
                            )}
                            {backendExperimentPickerError && (
                                <p className="backend-error">
                                    {backendExperimentPickerError}
                                </p>
                            )}
                            {!backendExperimentPickerLoading &&
                                !backendExperimentPickerError &&
                                experiments.length === 0 && (
                                    <p className="generation-help">
                                        No saved backend experiments found.
                                    </p>
                                )}
                            {!backendExperimentPickerError && (
                                <div className="experiment-picker-list">
                                    {experimentItems.map(
                                        ({
                                            experiment,
                                            profileNames,
                                            profileDescription,
                                            displayTitle,
                                        }) => {
                                            return (
                                                <button
                                                    key={experiment.experimentId}
                                                    type="button"
                                                    className="experiment-picker-item"
                                                    disabled={backendExperimentPickerLoading}
                                                    onClick={() =>
                                                        void selectBackendExperiment(
                                                            experiment.experimentId
                                                        )
                                                    }
                                                >
                                                    <strong>{displayTitle}</strong>
                                                    {profileDescription && (
                                                        <span className="experiment-picker-description">
                                                            {profileDescription}
                                                        </span>
                                                    )}
                                                    <span>
                                                        {experiment.status}
                                                        {" · "}
                                                        {experiment.virtualMachines.length} VM(s)
                                                        {" · "}
                                                        {experiment.createdAt}
                                                    </span>
                                                    {profileNames.length > 0 && (
                                                        <span>{experiment.experimentId}</span>
                                                    )}
                                                </button>
                                            );
                                        }
                                    )}
                                </div>
                            )}
                        </section>
                    </div>
                )}

                {backendMessage && (
                    <p className="backend-message">
                        {backendMessage}
                    </p>
                )}

                {backendError && (
                    <p className="backend-error">
                        {backendError}
                    </p>
                )}

                {activePage === "simulation" && (
                <div className="simulation-content">
                <section className="generation-panel">
                    <div className="section-label">
                        {t("dummyGeneration")}
                    </div>

                    <div className="generation-heading">
                        <div>
                            <h3>{t("generationControl")}</h3>
                            <p className="generation-help">
                                {t("generationHelp")}
                            </p>
                        </div>

                        <span
                            className={`generation-status status-${generationStatus.toLowerCase()}`}
                        >
                            {t(
                                `generationStatus${generationStatus}` as
                                    | "generationStatusIDLE"
                                    | "generationStatusRUNNING"
                                    | "generationStatusSTOPPED"
                                    | "generationStatusCOMPLETED"
                                    | "generationStatusFAILED"
                            )}
                        </span>
                    </div>

                    <div className="dummy-controls">
                        <button
                            type="button"
                            className="button primary"
                            onClick={startDummyGeneration}
                            disabled={
                                generationStatus === "RUNNING"
                            }
                        >
                            {t("startGeneration")}
                        </button>

                        <button
                            type="button"
                            className="button danger"
                            onClick={stopDummyGeneration}
                            disabled={
                                generationStatus !== "RUNNING"
                            }
                        >
                            {t("stopGeneration")}
                        </button>
                    </div>

                    <div
                        className="generation-progress-track"
                        aria-label={t("generationProgress")}
                    >
                        <div
                            className="generation-progress-value"
                            style={{
                                width: `${generationProgress}%`,
                            }}
                        />
                    </div>

                    <div className="generation-metrics">
                        <ResultMetric
                            label={t("generationProgress")}
                            value={`${generationProgress.toFixed(0)}%`}
                        />
                        <ResultMetric
                            label={t("generatedMessages")}
                            value={String(generatedMessageCount)}
                        />
                        <ResultMetric
                            label={t("transmittedMessages")}
                            value={String(
                                transmittedMessageCount
                            )}
                        />
                    </div>

                    {generationError && (
                        <p className="backend-error">
                            {generationError}
                        </p>
                    )}
                </section>

                <section className="comparison-panel">
                    <div className="section-label">TIME SERIES RESULTS</div>

                {simulationResult && (
                    <section className="results-panel">
                        <div className="section-label">
                            {t("simulationResults")}
                        </div>

                        <div className="results-grid">
                            <ResultMetric
                                label={t("runtime")}
                                value={`${simulationResult.runtimeMs.toFixed(0)} ms`}
                            />
                            <ResultMetric
                                label={t("iotCost")}
                                value={`$${simulationResult.totalIotCostUsd.toFixed(4)}`}
                            />
                            <ResultMetric
                                label={t("energyConsumption")}
                                value={`${simulationResult.totalEnergyConsumptionKwh.toFixed(5)} kWh`}
                            />
                            <ResultMetric
                                label={t("movedData")}
                                value={`${simulationResult.totalMovedDataMb.toFixed(2)} MB`}
                            />
                            <ResultMetric
                                label={t("simulatedTasks")}
                                value={String(
                                    simulationResult.totalVmTasksSimulated
                                )}
                            />
                            <ResultMetric
                                label={t("utilizedVms")}
                                value={String(
                                    simulationResult.numberOfVmsUtilized
                                )}
                            />
                            <ResultMetric
                                label="Average Task Completion Time"
                                value={`${(simulationResult.averageTaskCompletionTimeMs ?? 0).toFixed(2)} ms`}
                            />
                            <ResultMetric
                                label="95th percentile"
                                value={`${(simulationResult.taskCompletionTimeP95Ms ?? 0).toFixed(2)} ms`}
                            />
                            <ResultMetric
                                label="Overdue tasks"
                                value={`${simulationResult.overdueTaskCount ?? 0} (${((simulationResult.overdueTaskRate ?? 0) * 100).toFixed(2)}%)`}
                            />
                        </div>

                        <div className="result-bars">
                            <ResultBar
                                label={t("energyConsumption")}
                                value={simulationResult.totalEnergyConsumptionKwh}
                                digits={5}
                                max={Math.max(
                                    simulationResult.totalEnergyConsumptionKwh,
                                    1
                                )}
                            />
                            <ResultBar
                                label={t("movedData")}
                                value={simulationResult.totalMovedDataMb}
                                max={Math.max(
                                    simulationResult.totalMovedDataMb,
                                    1
                                )}
                            />
                            <ResultBar
                                label={t("simulatedTasks")}
                                value={simulationResult.totalVmTasksSimulated}
                                max={Math.max(
                                    simulationResult.totalVmTasksSimulated,
                                    1
                                )}
                            />
                        </div>
                        <ModelComparisonChart
                            runs={simulationRuns.filter((run) => run.result)}
                        />
                        <DistributionChart
                            distribution={simulationResult.taskCompletionTimeDistributionMs ?? {}}
                        />
                        <div className="comparison-table-wrapper">
                            <h4>Task Completion Time Distribution</h4>
                            <table className="comparison-table">
                                <thead>
                                    <tr>
                                        <th>Time Range</th>
                                        <th>Number of Tasks</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {Object.entries(
                                        simulationResult.taskCompletionTimeDistributionMs ?? {}
                                    ).map(([bucket, count]) => (
                                        <tr key={bucket}>
                                            <td>{bucket} ms</td>
                                            <td>{count}</td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>

                        <div className="dummy-controls">
                            <button
                                type="button"
                                className="button secondary"
                                onClick={sendResultToDummy}
                            >
                                {t("sendToDummy")}
                            </button>

                            {dummyMessage && (
                                <span className="backend-message">
                                    {dummyMessage}
                                </span>
                            )}

                            {dummyError && (
                                <span className="backend-error">
                                    {dummyError}
                                </span>
                            )}
                        </div>
                    </section>
                )}

                {simulationRuns.length > 0 && (
                    <section className="comparison-panel">
                        <div className="section-label">
                            {t("comparison")}
                        </div>

                        <h3>{t("comparisonTitle")}</h3>

                        <div className="comparison-table-wrapper">
                            <table className="comparison-table">
                                <thead>
                                    <tr>
                                        <th>{t("run")}</th>
                                        <th>Role</th>
                                        <th>Status</th>
                                        <th>{t("runtime")}</th>
                                        <th>{t("iotCost")}</th>
                                        <th>{t("energyConsumption")}</th>
                                        <th>{t("movedData")}</th>
                                        <th>{t("simulatedTasks")}</th>
                                        <th>Average Task Time</th>
                                        <th>95th percentile</th>
                                        <th>Overdue Tasks</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {simulationRuns.map(
                                        (run, index) => (
                                            <tr key={run.id}>
                                                <td>
                                                    {t("run")}{" "}
                                                    {index + 1}
                                                </td>
                                                <td>
                                                    {run.type}
                                                </td>
                                                <td>
                                                    {run.status}
                                                </td>
                                                {run.result ? (
                                                    <>
                                                        <td>{run.result.runtimeMs.toFixed(0)} ms</td>
                                                        <td>${run.result.totalIotCostUsd.toFixed(4)}</td>
                                                        <td>{run.result.totalEnergyConsumptionKwh.toFixed(5)} kWh</td>
                                                        <td>{run.result.totalMovedDataMb.toFixed(2)} MB</td>
                                                        <td>{run.result.totalVmTasksSimulated}</td>
                                                        <td>{run.result.averageTaskCompletionTimeMs?.toFixed(2) ?? "-"} ms</td>
                                                        <td>{run.result.taskCompletionTimeP95Ms?.toFixed(2) ?? "-"} ms</td>
                                                        <td>{run.result.overdueTaskCount ?? 0} ({((run.result.overdueTaskRate ?? 0) * 100).toFixed(2)}%)</td>
                                                    </>
                                                ) : (
                                                    <td colSpan={8} className="backend-error">
                                                        {run.errorMessage ?? "The run result is not available yet."}
                                                    </td>
                                                )}
                                            </tr>
                                        )
                                    )}
                                </tbody>
                            </table>
                        </div>
                    </section>
                )}

                    <div className="section-heading">
                        <div>
                            <h3>Generated and Predicted Load</h3>
                            <p>Compare time series by VM and model.</p>
                        </div>
                        <label className="vm-count-control">
                            VM
                            <select
                                value={activeVmName}
                                onChange={(event) => setSelectedVmName(event.target.value)}
                            >
                                {virtualMachines.map((vm) => (
                                    <option key={vm.id} value={vm.name}>{vm.name}</option>
                                ))}
                            </select>
                        </label>
                    </div>
                    {resultSeries.some((item) => item.points.length > 0) ? (
                        <TimeSeriesChart
                            title={`${activeVmName} load time series`}
                            series={resultSeries}
                        />
                    ) : (
                        <p className="generation-help">
                            Start data generation or prediction to display chart data.
                        </p>
                    )}
                    {activeVmPredictionSeries.length > 0 && (
                        <div className="prediction-values-panel">
                            <h4>{t("predictionValues")} — {activeVmName}</h4>
                            <p className="generation-help">
                                {predictionPointCount} forecast values, every {predictionIntervalSeconds} seconds.
                            </p>
                            <div className="comparison-table-wrapper">
                                <table className="comparison-table">
                                    <thead>
                                        <tr>
                                            <th>{t("forecastTime")}</th>
                                            {activeVmPredictionSeries.map(({ model }) => (
                                                <th key={model}>
                                                    {t("predictedLoad")} ({model})
                                                </th>
                                            ))}
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {Array.from(
                                            { length: predictionPointCount },
                                            (_, index) => (
                                                <tr key={index}>
                                                    <td>+{(index + 1) * predictionIntervalSeconds} s</td>
                                                    {activeVmPredictionSeries.map(({ model, values }) => (
                                                        <td key={model}>
                                                            {values[index] === undefined
                                                                ? "—"
                                                                : `${values[index].toFixed(2)}%`}
                                                        </td>
                                                    ))}
                                                </tr>
                                            )
                                        )}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    )}
                    <div className="scaling-timeline">
                        <h4>Scaling Recommendations</h4>
                        {scalingRecommendations.length > 0 ? (
                            <ol>
                                {scalingRecommendations
                                    .filter((recommendation) => recommendation.vmName === activeVmName)
                                    .map((recommendation, index) => (
                                        <li key={`${recommendation.vmName}-${recommendation.recommendedLaunchAtSeconds}-${index}`}>
                                            {recommendation.recommendedLaunchAtSeconds}s - {recommendation.action}:
                                            {" "}start {recommendation.recommendedVmCount} VM(s)
                                            {" "}({recommendation.predictedLoad.toFixed(1)}%)
                                        </li>
                                    ))}
                            </ol>
                        ) : (
                            <p className="generation-help">No scaling events reached the threshold.</p>
                        )}
                    </div>
                </section>
                </div>
                )}

                {activePage === "setup" && (
                <>
                <div className="profile-tabs">
                    {profiles.map((profile) => (
                        <button
                            key={profile.id}
                            type="button"
                            className={
                                profile.id === selectedProfileId
                                    ? "profile-tab active"
                                    : "profile-tab"
                            }
                            onClick={() =>
                                setSelectedProfileId(profile.id)
                            }
                        >
                            <strong>{profile.name}</strong>
                            {profile.description && (
                                <span className="profile-tab-description">
                                    {profile.description}
                                </span>
                            )}
                        </button>
                    ))}
                </div>

                {selectedProfile && (
                    <div className="configuration-grid">
                        <LoadProfileForm
                            profile={selectedProfile}
                            onUpdate={updateProfile}
                            actions={
                                <div className="profile-utility-actions profile-form-actions">
                                    <button
                                        type="button"
                                        className="button secondary"
                                        onClick={() =>
                                            setShowJson((current) => !current)
                                        }
                                    >
                                        {showJson ? "Close JSON" : "Preview JSON"}
                                    </button>
                                    <button
                                        type="button"
                                        className="button secondary"
                                        onClick={downloadJson}
                                    >
                                        Download JSON
                                    </button>
                                    <button
                                        type="button"
                                        className="button secondary"
                                        onClick={downloadCsv}
                                    >
                                        Download CSV
                                    </button>
                                </div>
                            }
                        />

                        <div className="preview-panel">
                            <div className="section-label">
                                {t("preview")}
                            </div>

                            <h3>{t("loadPreview")}</h3>

                            <LoadPreviewChart
                                points={previewPoints}
                            />
                        </div>
                    </div>
                )}
                </>
                )}
            </section>
            )}
        </main>
    );
}

type ExperimentSort = {
    key: "name" | "date";
    ascending: boolean;
};

function ResultMetric({
    label,
    value,
}: {
    label: string;
    value: string;
}) {
    return (
        <div className="result-metric">
            <span>{label}</span>
            <strong>{value}</strong>
        </div>
    );
}

function ResultBar({
    label,
    value,
    max,
    digits = 2,
}: {
    label: string;
    value: number;
    max: number;
    digits?: number;
}) {
    const percentage = Math.max(
        0,
        Math.min(100, (value / max) * 100)
    );

    return (
        <div className="result-bar">
            <div className="result-bar-heading">
                <span>{label}</span>
                <strong>{value.toFixed(digits)}</strong>
            </div>
            <div className="result-bar-track">
                <div
                    className="result-bar-value"
                    style={{ width: `${percentage}%` }}
                />
            </div>
        </div>
    );
}

function ModelComparisonChart({
    runs,
}: {
    runs: SimulationRun[];
}) {
    const metrics = [
        {
            label: "Average Task Time",
            getValue: (result: SimulationResult) => result.averageTaskCompletionTimeMs ?? 0,
            unit: " ms",
        },
        {
            label: "95th percentile",
            getValue: (result: SimulationResult) => result.taskCompletionTimeP95Ms ?? 0,
            unit: " ms",
        },
        {
            label: "Overdue Task Rate",
            getValue: (result: SimulationResult) => (result.overdueTaskRate ?? 0) * 100,
            unit: "%",
        },
    ];

    if (runs.length < 2) {
        return null;
    }

    return (
        <div className="metric-visualization">
            <h4>Detailed Model Comparison</h4>
            {metrics.map((metric) => {
                const max = Math.max(
                    ...runs.map((run) => metric.getValue(run.result!)),
                    1
                );
                return (
                    <div className="metric-chart" key={metric.label}>
                        <span className="metric-chart-label">{metric.label}</span>
                        {runs.map((run) => {
                            const value = metric.getValue(run.result!);
                            return (
                                <div className="metric-chart-row" key={`${metric.label}-${run.id}`}>
                                    <span>{run.type}</span>
                                    <div className="metric-chart-track">
                                        <div
                                            className="metric-chart-value"
                                            style={{ width: `${(value / max) * 100}%` }}
                                        />
                                    </div>
                                    <strong>{value.toFixed(2)}{metric.unit}</strong>
                                </div>
                            );
                        })}
                    </div>
                );
            })}
        </div>
    );
}

function DistributionChart({
    distribution,
}: {
    distribution: Record<string, number>;
}) {
    const entries = Object.entries(distribution);
    if (entries.length === 0) {
        return null;
    }
    const max = Math.max(...entries.map(([, count]) => count), 1);
    return (
        <div className="metric-visualization">
            <h4>Task Completion Time Distribution</h4>
            <div className="distribution-chart">
                {entries.map(([bucket, count]) => (
                    <div className="distribution-column" key={bucket}>
                        <div
                            className="distribution-value"
                            style={{ height: `${(count / max) * 100}%` }}
                            title={`${count} task`}
                        />
                        <span>{bucket}</span>
                    </div>
                ))}
            </div>
        </div>
    );
}

export default DashboardPage;