import { useLanguage } from "../../language/LanguageContext";
import type {
    LoadProfile,
    NetworkProfile,
    VirtualMachine,
} from "../../types/dashboard";

type VmCardProps = {
    vm: VirtualMachine;
    profiles: LoadProfile[];
    onUpdate: (
        vmId: string,
        field: keyof VirtualMachine,
        value: string | number | NetworkProfile
    ) => void;
};

function VmCard({
                    vm,
                    profiles,
                    onUpdate,
                }: VmCardProps) {
    const { t } = useLanguage();

    const updateNetworkProfile = (
        field:
            | "bandwidthKbps"
            | "latencyMs"
            | "packetLossPercent"
            | "requestRatePerSecond",
        value: number
    ) => {
        onUpdate(vm.id, "networkProfile", {
            ...vm.networkProfile,
            [field]: value,
        });
    };

    const assignedProfile = profiles.some(
        (profile) => profile.id === vm.loadProfileId
    );

    return (
        <article className="vm-card">
            <div className="vm-card-header">
                <div>
                    <span className="vm-id">{vm.id}</span>
                    <h3>{vm.name}</h3>
                </div>

                <span className="online-badge">
                    {assignedProfile
                        ? t("configured")
                        : t("unconfigured")}
                </span>
            </div>

            <label>
                {t("vmName")}
                <input
                    value={vm.name}
                    onChange={(event) =>
                        onUpdate(vm.id, "name", event.target.value)
                    }
                />
            </label>

            <div className="form-grid">
                <label>
                    {t("cpuCores")}
                    <input
                        type="number"
                        min="1"
                        value={vm.cpuCores}
                        onChange={(event) =>
                            onUpdate(
                                vm.id,
                                "cpuCores",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>

                <label>
                    {t("memory")}
                    <input
                        type="number"
                        min="512"
                        step="512"
                        value={vm.memoryMb}
                        onChange={(event) =>
                            onUpdate(
                                vm.id,
                                "memoryMb",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>
            </div>

            <label>
                {t("computeCapacity")}
                <input
                    type="number"
                    min="1"
                    value={vm.computeCapacity}
                    onChange={(event) =>
                        onUpdate(
                            vm.id,
                            "computeCapacity",
                            Number(event.target.value)
                        )
                    }
                />
            </label>

            <label>
                {t("seed")}
                <input
                    type="number"
                    min="0"
                    value={vm.seed}
                    onChange={(event) =>
                        onUpdate(
                            vm.id,
                            "seed",
                            Number(event.target.value)
                        )
                    }
                />
            </label>

            <label>
                {t("loadProfile")}
                <select
                    value={vm.loadProfileId}
                    onChange={(event) =>
                        onUpdate(
                            vm.id,
                            "loadProfileId",
                            event.target.value
                        )
                    }
                >
                    <option value="">
                        {t("noProfile")}
                    </option>

                    {profiles.map((profile) => (
                        <option key={profile.id} value={profile.id}>
                            {profile.name}
                        </option>
                    ))}
                </select>
            </label>

            <div className="section-label">
                {t("networkProfile")}
            </div>

            <div className="form-grid">
                <label>
                    {t("bandwidth")}
                    <input
                        type="number"
                        min="0"
                        value={vm.networkProfile.bandwidthKbps}
                        onChange={(event) =>
                            updateNetworkProfile(
                                "bandwidthKbps",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>

                <label>
                    {t("latency")}
                    <input
                        type="number"
                        min="0"
                        value={vm.networkProfile.latencyMs}
                        onChange={(event) =>
                            updateNetworkProfile(
                                "latencyMs",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>

                <label>
                    {t("packetLoss")}
                    <input
                        type="number"
                        min="0"
                        max="100"
                        value={vm.networkProfile.packetLossPercent}
                        onChange={(event) =>
                            updateNetworkProfile(
                                "packetLossPercent",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>

                <label>
                    {t("requestsPerSecond")}
                    <input
                        type="number"
                        min="0"
                        value={
                            vm.networkProfile.requestRatePerSecond
                        }
                        onChange={(event) =>
                            updateNetworkProfile(
                                "requestRatePerSecond",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>
            </div>
        </article>
    );
}

export default VmCard;