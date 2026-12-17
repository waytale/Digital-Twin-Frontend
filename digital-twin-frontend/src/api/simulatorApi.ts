import type {
    LoadProfile,
    VirtualMachine,
} from "../types/dashboard";

export type SimulatorRequestType =
    | "UPDATE"
    | "REQUEST PREDICTION"
    | "REQUEST FUTURE BEHAVIOUR";

type SimulatorVmData = {
    name: string;
    cpu: number;
    ram: number;
    coreProcessingPower: number;
    startupProcess: number;
    reqDisk: number;
    pricePerTick: number;
    status: string;
    type: string;
    networkTraffic: number;
    usage: number;
    dataSinceLastSave: number;
    loadProfileId: string;
};

type SimulatorLoadProfile = LoadProfile;

export type PredictionConfig = {
    basedOnLast: number;
    predictionLength: number;
    modelType: string;
    threshold: number;
    featureName: string;
};

export type SimulatorRequestPayload = {
    requestType: SimulatorRequestType;
    vmsCount: number;
    timestamp: string;
    vmData: SimulatorVmData[];
    basedOnLast: number;
    predictionLength: number;
    modelType: string;
    threshold: number;
    featureName: string;
    loadProfiles: SimulatorLoadProfile[];
    scenarioDurationSeconds: number;
    experimentId?: string;
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"];
    baselineEnabled?: boolean;
    predictionWithoutScalingEnabled?: boolean;
    predictionWithScalingEnabled?: boolean;
    physicalMachineCount?: number;
};

export type SimulationResult = {
    runtimeMs: number;
    runtimeMinutes: number;
    runtimeHours: number;
    totalIotCostUsd: number;
    totalEnergyConsumptionKwh: number;
    totalMovedDataMb: number;
    totalVmTasksSimulated: number;
    numberOfVmsUtilized: number;
    averageTaskCompletionTimeMs?: number;
    taskCompletionTimeP95Ms?: number;
    overdueTaskCount?: number;
    overdueTaskRate?: number;
    taskDeadlineMs?: number;
    taskCompletionTimeDistributionMs?: Record<string, number>;
};

export type ScalingRecommendation = {
    vmName: string;
    action: "SCALE_OUT" | string;
    recommendedLaunchAtSeconds: number;
    predictedLoad: number;
    threshold: number;
    currentVmCount: number;
    recommendedVmCount: number;
    reason: string;
};

export type ExperimentResults = {
    samples: Array<{ vmName: string; timestamp: string; time: number; load: number }>;
    predictions: Array<{
        modelType: string;
        createdAt: string;
        prediction: Record<string, number[]>;
    }>;
};

export type SimulatorResponse = {
    message: string;
    result: SimulationResult | null;
    prediction?: Record<string, number[]>;
    simulations?: Record<string, {
        runId: string;
        status: string;
        result?: SimulationResult;
        errorMessage?: string;
    }>;
    scalingRecommendations?: ScalingRecommendation[];
};

export type DummyGenerationStatus = {
    status: string;
    running: boolean;
    progressPercent: number;
    generatedMessages: number;
    transmittedMessages: number;
    error?: string;
};

const isNumber = (value: unknown): value is number =>
    typeof value === "number" && Number.isFinite(value);

function readErrorMessage(responseText: string): string | null {
    try {
        const body = JSON.parse(responseText) as unknown;
        if (body && typeof body === "object") {
            const data = body as Record<string, unknown>;
            for (const key of ["errorMessage", "message", "detail", "error"]) {
                if (typeof data[key] === "string" && data[key].trim()) {
                    return data[key].trim();
                }
            }
        }
    } catch {
        const text = responseText.trim();
        return text && !text.startsWith("<") ? text : null;
    }
    return null;
}

function isDummyGenerationStatus(
    value: unknown
): value is DummyGenerationStatus {
    if (!value || typeof value !== "object" || Array.isArray(value)) {
        return false;
    }

    const data = value as Record<string, unknown>;
    return typeof data.status === "string" &&
        typeof data.running === "boolean" &&
        isNumber(data.progressPercent) &&
        isNumber(data.generatedMessages) &&
        isNumber(data.transmittedMessages);
}

async function readDummyGenerationResponse(
    response: Response,
    action: string
): Promise<DummyGenerationStatus> {
    const responseText = await response.text();
    const detail = readErrorMessage(responseText);

    if (!response.ok) {
        throw new Error(
            `Failed to ${action}: ${response.status}. ${
                detail ?? "The Dummy App may not be running on port 8082."
            }`
        );
    }

    let body: unknown;
    try {
        body = JSON.parse(responseText) as unknown;
    } catch {
        throw new Error(
            `The Dummy App returned an empty or invalid response while trying to ${action}.`
        );
    }
    if (!isDummyGenerationStatus(body)) {
        throw new Error(
            `The Dummy App returned an unexpected response while trying to ${action}.`
        );
    }
    return body;
}

function readSimulationResult(
    value: unknown
): SimulationResult | null {
    if (!value || typeof value !== "object") {
        return null;
    }

    const data = value as Record<string, unknown>;
    const runtimeMs = data.runtimeMs ?? data.runtime_ms;
    const runtimeMinutes =
        data.runtimeMinutes ?? data.runtime_minutes;
    const runtimeHours = data.runtimeHours ?? data.runtime_hours;
    const totalIotCostUsd =
        data.totalIotCostUsd ?? data.total_iot_cost_usd;
    const totalEnergyConsumptionKwh =
        data.totalEnergyConsumptionKwh ??
        data.total_energy_consumption_kwh;
    const totalMovedDataMb =
        data.totalMovedDataMb ?? data.total_moved_data_mb;
    const totalVmTasksSimulated =
        data.totalVmTasksSimulated ??
        data.total_vm_tasks_simulated;
    const numberOfVmsUtilized =
        data.numberOfVmsUtilized ??
        data.number_of_vms_utilized;

    if (
        !isNumber(runtimeMs) ||
        !isNumber(runtimeMinutes) ||
        !isNumber(runtimeHours) ||
        !isNumber(totalIotCostUsd) ||
        !isNumber(totalEnergyConsumptionKwh) ||
        !isNumber(totalMovedDataMb) ||
        !isNumber(totalVmTasksSimulated) ||
        !isNumber(numberOfVmsUtilized)
    ) {
        return null;
    }

    return {
        runtimeMs,
        runtimeMinutes,
        runtimeHours,
        totalIotCostUsd,
        totalEnergyConsumptionKwh,
        totalMovedDataMb,
        totalVmTasksSimulated,
        numberOfVmsUtilized,
        averageTaskCompletionTimeMs: readOptionalNumber(
            data.averageTaskCompletionTimeMs ?? data.average_task_completion_time_ms
        ),
        taskCompletionTimeP95Ms: readOptionalNumber(
            data.taskCompletionTimeP95Ms ?? data.task_completion_time_p95_ms
        ),
        overdueTaskCount: readOptionalNumber(
            data.overdueTaskCount ?? data.overdue_task_count
        ),
        overdueTaskRate: readOptionalNumber(
            data.overdueTaskRate ?? data.overdue_task_rate
        ),
        taskDeadlineMs: readOptionalNumber(
            data.taskDeadlineMs ?? data.task_deadline_ms
        ),
        taskCompletionTimeDistributionMs:
            readOptionalDistribution(
                data.taskCompletionTimeDistributionMs ??
                data.task_completion_time_distribution_ms
            ),
    };
}

function readOptionalNumber(value: unknown): number | undefined {
    return isNumber(value) ? value : undefined;
}

function readOptionalDistribution(
    value: unknown
): Record<string, number> | undefined {
    if (!value || typeof value !== "object") {
        return undefined;
    }
    const distribution: Record<string, number> = {};
    for (const [key, count] of Object.entries(value)) {
        if (isNumber(count)) {
            distribution[key] = count;
        }
    }
    return distribution;
}

// A VM által percenként mozgatott adat (MB) a beállított sávszélesség teljes kihasználásával:
// kbit/s * 60 s / 8 = kB/perc, / 1000 = MB/perc, a csomagvesztéssel csökkentve.
function estimateDataPerMinuteMb(vm: VirtualMachine): number {
    const { bandwidthKbps, packetLossPercent } = vm.networkProfile;
    const megabytes = (bandwidthKbps * 60) / 8 / 1000 * (1 - packetLossPercent / 100);
    return Math.max(0, Math.round(megabytes));
}

export function createSimulatorPayload(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    requestType: SimulatorRequestType,
    predictionConfig: PredictionConfig,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60
): SimulatorRequestPayload {
    return {
        requestType,
        vmsCount: virtualMachines.length,
        timestamp: new Date().toISOString(),
        basedOnLast: predictionConfig.basedOnLast,
        predictionLength: predictionConfig.predictionLength,
        modelType: predictionConfig.modelType,
        threshold: predictionConfig.threshold,
        featureName: predictionConfig.featureName,
        loadProfiles: profiles,
        scenarioDurationSeconds,
        simulationConfiguration,
        experimentId,
        baselineEnabled: simulationConfiguration?.baselineEnabled,
        predictionWithoutScalingEnabled: simulationConfiguration?.predictionWithoutScalingEnabled,
        predictionWithScalingEnabled: simulationConfiguration?.predictionWithScalingEnabled,
        physicalMachineCount: simulationConfiguration?.physicalMachineCount,
        vmData: virtualMachines.map((vm) => {
            const loadProfile =
                profiles.find(
                    (profile) => profile.id === vm.loadProfileId
                ) ?? null;

            return {
                name: vm.name,
                cpu: vm.cpuCores,
                ram: vm.memoryMb,
                coreProcessingPower: vm.computeCapacity,
                startupProcess: 0,
                reqDisk: 0,
                pricePerTick: 0,
                status: loadProfile
                    ? "CONFIGURED"
                    : "UNCONFIGURED",
                type: "VM",
                networkTraffic:
                Math.round(vm.networkProfile.requestRatePerSecond),
                usage: loadProfile?.startLoad ?? 0,
                dataSinceLastSave: estimateDataPerMinuteMb(vm),
                loadProfileId: vm.loadProfileId,
            };
        }),
    };
}

export type ExperimentPayload = {
    experimentId?: string;
    status: "DRAFT" | "CONFIGURED";
    virtualMachines: Array<{
        name: string;
        cpuCores: number;
        memoryMb: number;
        computeCapacity: number;
        seed: number;
        bandwidthKbps: number;
        latencyMs: number;
        packetLossPercent: number;
        requestRatePerSecond: number;
        loadProfileId: string;
    }>;
    loadProfiles: LoadProfile[];
    predictionConfiguration: PredictionConfig;
    simulationConfiguration: {
        baselineEnabled: boolean;
        predictionWithoutScalingEnabled: boolean;
        predictionWithScalingEnabled: boolean;
        physicalMachineCount: number;
    };
    scenarioDurationSeconds: number;
};

export type ExperimentRecord = Omit<ExperimentPayload, "status"> & {
    experimentId: string;
    status: "DRAFT" | "CONFIGURED" | "RUNNING" | "COMPLETED" | "FAILED" | "STOPPED";
    displayName?: string;
    createdAt: string;
    updatedAt?: string;
    errorMessage?: string;
};

export type SimulationRunStatus = {
    runId: string;
    simulationType: string;
    status: string;
    startedAt?: string;
    completedAt?: string;
    result?: SimulationResult;
    errorMessage?: string;
};

export function createExperimentPayload(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    simulationConfiguration: ExperimentPayload["simulationConfiguration"],
    scenarioDurationSeconds: number
): ExperimentPayload {
    return {
        status: "CONFIGURED",
        virtualMachines: virtualMachines.map((vm) => ({
            name: vm.name,
            cpuCores: vm.cpuCores,
            memoryMb: vm.memoryMb,
            computeCapacity: vm.computeCapacity,
            seed: vm.seed,
            bandwidthKbps: vm.networkProfile.bandwidthKbps,
            latencyMs: vm.networkProfile.latencyMs,
            packetLossPercent: vm.networkProfile.packetLossPercent,
            requestRatePerSecond: vm.networkProfile.requestRatePerSecond,
            loadProfileId: vm.loadProfileId,
        })),
        loadProfiles: profiles,
        predictionConfiguration: predictionConfig,
        simulationConfiguration,
        scenarioDurationSeconds,
    };
}

export async function saveExperiment(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    simulationConfiguration: ExperimentPayload["simulationConfiguration"],
    scenarioDurationSeconds: number
): Promise<ExperimentRecord> {
    const response = await fetch("/api/experiments", {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify(
            createExperimentPayload(
                virtualMachines,
                profiles,
                predictionConfig,
                simulationConfiguration,
                scenarioDurationSeconds
            )
        ),
    });

    if (!response.ok) {
        throw new Error(`Failed to save experiment: ${response.status}`);
    }

    return response.json() as Promise<ExperimentRecord>;
}

export async function listExperiments(): Promise<ExperimentRecord[]> {
    const response = await fetch("/api/experiments");
    if (!response.ok) {
        throw new Error(
            `Failed to retrieve experiments: ${response.status}`
        );
    }
    return response.json() as Promise<ExperimentRecord[]>;
}

export async function deleteExperiment(experimentId: string): Promise<void> {
    const response = await fetch(`/api/experiments/${experimentId}`, {
        method: "DELETE",
    });
    if (!response.ok) {
        throw new Error(`Failed to delete experiment: ${response.status}`);
    }
}

export async function getExperiment(
    experimentId: string
): Promise<ExperimentRecord> {
    const response = await fetch(`/api/experiments/${experimentId}`);
    if (!response.ok) {
        throw new Error(
            `Failed to retrieve experiment: ${response.status}`
        );
    }

    return response.json() as Promise<ExperimentRecord>;
}

export async function getSimulationRun(
    runId: string
): Promise<SimulationRunStatus> {
    const response = await fetch(`/api/simulation-runs/${runId}`);
    if (!response.ok) {
        throw new Error(`Failed to retrieve simulation run: ${response.status}`);
    }
    return response.json() as Promise<SimulationRunStatus>;
}

export async function listSimulationRunsForExperiment(
    experimentId: string
): Promise<SimulationRunStatus[]> {
    const response = await fetch(`/api/simulation-runs/experiment/${experimentId}`);
    if (!response.ok) {
        throw new Error(`Failed to retrieve experiment runs: ${response.status}`);
    }
    return response.json() as Promise<SimulationRunStatus[]>;
}

export async function sendSimulatorRequest(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    requestType: SimulatorRequestType,
    predictionConfig: PredictionConfig,
    signal?: AbortSignal,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60
): Promise<SimulatorResponse> {
    const payload = createSimulatorPayload(
        virtualMachines,
        profiles,
        requestType,
        predictionConfig,
        simulationConfiguration,
        experimentId,
        scenarioDurationSeconds
    );

    const response = await fetch(
        "/api/simulator/request",
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
            },
            signal,
            body: JSON.stringify(payload),
        }
    );

    const responseText = await response.text();

    if (!response.ok) {
        const detail = readErrorMessage(responseText);
        throw new Error(detail
            ? `Backend request failed: ${response.status}. ${detail}`
            : `Backend request failed: ${response.status}`);
    }

    const parsedBody = (() => {
        try {
            return JSON.parse(responseText) as unknown;
        } catch {
            return null;
        }
    })();
    const prediction = parsedBody && typeof parsedBody === "object"
        && "prediction" in parsedBody
        && parsedBody.prediction && typeof parsedBody.prediction === "object"
        ? Object.fromEntries(
            Object.entries(parsedBody.prediction).map(([key, value]) => [
                key,
                Array.isArray(value)
                    ? value.filter(isNumber)
                    : [],
            ])
        )
        : undefined;
    const result = parsedBody && typeof parsedBody === "object" && "result" in parsedBody
        ? readSimulationResult(parsedBody.result)
        : readSimulationResult(parsedBody);
    const simulations = parsedBody && typeof parsedBody === "object"
        && "simulations" in parsedBody
        && parsedBody.simulations && typeof parsedBody.simulations === "object"
        ? Object.fromEntries(
            Object.entries(parsedBody.simulations).map(([key, value]) => {
                const item = value as Record<string, unknown>;
                return [key, {
                    runId: String(item.runId),
                    status: String(item.status),
                    result: readSimulationResult(item.result) ?? undefined,
                    errorMessage: typeof item.errorMessage === "string"
                        ? item.errorMessage
                        : undefined,
                }];
            })
        )
        : undefined;
    const scalingRecommendations = parsedBody && typeof parsedBody === "object"
        && "scalingRecommendations" in parsedBody
        && Array.isArray(parsedBody.scalingRecommendations)
        ? parsedBody.scalingRecommendations as ScalingRecommendation[]
        : undefined;

    return {
        message: responseText,
        result,
        prediction,
        simulations,
        scalingRecommendations,
    };
}

export async function getExperimentResults(
    experimentId: string
): Promise<ExperimentResults> {
    const response = await fetch(`/api/experiments/${experimentId}/results`);
    if (!response.ok) {
        throw new Error(`Failed to retrieve experiment results: ${response.status}`);
    }
    return response.json() as Promise<ExperimentResults>;
}

export async function sendResultToDummyApp(
    result: SimulationResult
): Promise<string> {
    const response = await fetch(
        "/dummy/receiveData",
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
            },
            body: JSON.stringify(result),
        }
    );

    const responseText = await response.text();

    if (!response.ok) {
        throw new Error(
            `Dummy app request failed: ${response.status}`
        );
    }

    return responseText;
}

export function getSimulatorJson(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    requestType: SimulatorRequestType = "UPDATE",
    predictionConfig: PredictionConfig = {
        basedOnLast: 1,
        predictionLength: 1,
        modelType: "linear_regression",
        threshold: 0.8,
        featureName: "CPU",
    },
    scenarioDurationSeconds = 60
): string {
    return JSON.stringify(
        createSimulatorPayload(
            virtualMachines,
            profiles,
            requestType,
            predictionConfig
            , undefined, undefined, scenarioDurationSeconds
        ),
        null,
        2
    );
}

export async function saveConfiguration(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    signal?: AbortSignal,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60
): Promise<SimulatorResponse> {
    return sendSimulatorRequest(
        virtualMachines,
        profiles,
        "UPDATE",
        predictionConfig,
        signal,
        simulationConfiguration,
        experimentId,
        scenarioDurationSeconds
    );
}

export async function startPrediction(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60
): Promise<SimulatorResponse> {
    return sendSimulatorRequest(
        virtualMachines,
        profiles,
        "REQUEST PREDICTION",
        predictionConfig,
        undefined,
        simulationConfiguration,
        experimentId,
        scenarioDurationSeconds
    );
}

export async function startFutureBehaviour(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60
): Promise<SimulatorResponse> {
    return sendSimulatorRequest(
        virtualMachines,
        profiles,
        "REQUEST FUTURE BEHAVIOUR",
        predictionConfig,
        undefined,
        simulationConfiguration,
        experimentId,
        scenarioDurationSeconds
    );
}

export async function startDummyGeneration(
    virtualMachines: VirtualMachine[],
    profiles: LoadProfile[],
    predictionConfig: PredictionConfig,
    simulationConfiguration?: ExperimentPayload["simulationConfiguration"],
    experimentId?: string,
    scenarioDurationSeconds = 60,
    signal?: AbortSignal
): Promise<DummyGenerationStatus> {
    const response = await fetch("/dummy/generation/start", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal,
        body: JSON.stringify(createSimulatorPayload(
            virtualMachines, profiles, "UPDATE", predictionConfig,
            simulationConfiguration, experimentId
            , scenarioDurationSeconds
        )),
    });
    return readDummyGenerationResponse(response, "start data generation");
}

export async function stopDummyGeneration(): Promise<DummyGenerationStatus> {
    const response = await fetch("/dummy/generation/stop", { method: "POST" });
    return readDummyGenerationResponse(response, "stop data generation");
}

export async function getDummyGenerationStatus(): Promise<DummyGenerationStatus> {
    const response = await fetch("/dummy/generation/status");
    return readDummyGenerationResponse(response, "retrieve data generation status");
}