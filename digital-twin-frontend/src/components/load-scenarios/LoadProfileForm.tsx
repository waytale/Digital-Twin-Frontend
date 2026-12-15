import type { ReactNode } from "react";
import { useLanguage } from "../../language/LanguageContext";
import type {
    LoadProfile,
    LoadProfileType,
} from "../../types/dashboard";

type LoadProfileFormProps = {
    profile: LoadProfile;
    onUpdate: (
        field: keyof LoadProfile,
        value: string | number | number[]
    ) => void;
    actions: ReactNode;
};

function LoadProfileForm({
                             profile,
                             onUpdate,
                             actions,
                         }: LoadProfileFormProps) {
    const { t } = useLanguage();

    return (
        <div className="profile-form">
            <div className="form-grid two-columns">
                <label>
                    {t("profileName")}

                    <input
                        maxLength={80}
                        value={profile.name}
                        onChange={(event) =>
                            onUpdate("name", event.target.value)
                        }
                    />
                </label>

                <label>
                    {t("profileType")}

                    <select
                        value={profile.type}
                        onChange={(event) =>
                            onUpdate(
                                "type",
                                event.target.value as LoadProfileType
                            )
                        }
                    >
                        <option value="CONSTANT">
                            {t("constant")}
                        </option>

                        <option value="RAMP_UP">
                            {t("rampUp")}
                        </option>

                        <option value="RAMP_DOWN">
                            {t("rampDown")}
                        </option>

                        <option value="SPIKE">
                            {t("spike")}
                        </option>

                        <option value="RANDOM">
                            {t("random")}
                        </option>
                    </select>
                </label>
            </div>

            <label>
                {t("profileDescription")}
                <textarea
                    rows={3}
                    maxLength={500}
                    value={profile.description}
                    placeholder={t("profileDescriptionPlaceholder")}
                    onChange={(event) =>
                        onUpdate("description", event.target.value)
                    }
                />
            </label>

            <div className="form-grid two-columns">
                <label>
                    {t("duration")}

                    <input
                        type="number"
                        min="1"
                        value={profile.durationSeconds}
                        onChange={(event) =>
                            onUpdate(
                                "durationSeconds",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>

                <label>
                    {t("sampling")}

                    <input
                        type="number"
                        min="1"
                        value={profile.samplingSeconds}
                        onChange={(event) =>
                            onUpdate(
                                "samplingSeconds",
                                Number(event.target.value)
                            )
                        }
                    />
                </label>
            </div>

            {(profile.type === "CONSTANT" ||
                profile.type === "RAMP_UP" ||
                profile.type === "RAMP_DOWN") && (
                <div className="form-grid two-columns">
                    <label>
                        {t("startLoad")}

                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.startLoad}
                            onChange={(event) =>
                                onUpdate(
                                    "startLoad",
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>

                    <label>
                        {t("endLoad")}

                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.endLoad}
                            onChange={(event) =>
                                onUpdate(
                                    "endLoad",
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>
                </div>
            )}

            {profile.type === "SPIKE" && (
                <>
                <div className="form-grid three-columns">
                    <label>
                        {t("spikeCount")}

                        <input
                            type="number"
                            min="1"
                            value={profile.spikeCount}
                            onChange={(event) =>
                                onUpdate(
                                    "spikeCount",
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>

                    <label>
                        {t("spikeDuration")}

                        <input
                            type="number"
                            min="1"
                            value={profile.spikeDurationSeconds}
                            onChange={(event) =>
                                onUpdate(
                                    "spikeDurationSeconds",
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>

                    <label>
                        {t("spikeIntensity")}

                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.spikeIntensity}
                            onChange={(event) =>
                                onUpdate(
                                    "spikeIntensity",
                                    Number(event.target.value)
                                )
                            }
                        />
                    </label>
                </div>
                <label>
                    Spike start times (s, comma-separated)
                    <input
                        type="text"
                        value={profile.spikeStartSeconds.join(", ")}
                        onChange={(event) =>
                            onUpdate(
                                "spikeStartSeconds",
                                event.target.value
                                    .split(",")
                                    .map((value) => Number(value.trim()))
                                    .filter((value) => Number.isFinite(value))
                            )
                        }
                    />
                </label>
                </>
            )}

            {profile.type === "RANDOM" && (
                <div className="form-grid three-columns">
                    <label>
                        {t("randomness")}
                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.randomness}
                            onChange={(event) =>
                                onUpdate("randomness", Number(event.target.value))
                            }
                        />
                    </label>
                    <label>
                        Random minimum (%)
                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.randomMinLoad}
                            onChange={(event) =>
                                onUpdate("randomMinLoad", Number(event.target.value))
                            }
                        />
                    </label>
                    <label>
                        Random maximum (%)
                        <input
                            type="number"
                            min="0"
                            max="100"
                            value={profile.randomMaxLoad}
                            onChange={(event) =>
                                onUpdate("randomMaxLoad", Number(event.target.value))
                            }
                        />
                    </label>
                    <label>
                        Random seed
                        <input
                            type="number"
                            min="0"
                            value={profile.randomSeed}
                            onChange={(event) =>
                                onUpdate("randomSeed", Number(event.target.value))
                            }
                        />
                    </label>
                </div>
            )}

            {actions}
        </div>
    );
}

export default LoadProfileForm;