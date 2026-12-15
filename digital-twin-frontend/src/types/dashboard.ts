export type LoadProfileType =
    | "CONSTANT"
    | "RAMP_UP"
    | "RAMP_DOWN"
    | "SPIKE"
    | "RANDOM";

export type NetworkProfile = {
    bandwidthKbps: number;
    latencyMs: number;
    packetLossPercent: number;
    requestRatePerSecond: number;
};

export type VirtualMachine = {
    id: string;
    name: string;
    cpuCores: number;
    memoryMb: number;
    computeCapacity: number;
    loadProfileId: string;
    seed: number;
    networkProfile: NetworkProfile;
};

export type LoadProfile = {
    id: string;
    name: string;
    description: string;
    type: LoadProfileType;
    durationSeconds: number;
    samplingSeconds: number;
    startLoad: number;
    endLoad: number;
    spikeCount: number;
    spikeDurationSeconds: number;
    spikeIntensity: number;
    spikeStartSeconds: number[];
    randomness: number;
    randomMinLoad: number;
    randomMaxLoad: number;
    randomSeed: number;
};

export type PreviewPoint = {
    time: number;
    load: number;
};