const digitalTwinUrl = process.env.DIGITAL_TWIN_URL ?? "http://localhost:8080";
const dummyUrl = process.env.DUMMY_URL ?? "http://localhost:8082";

const checks = [
    ["Digital Twin integrity", `${digitalTwinUrl}/simulator/integrity-check`],
    ["Experiment listing", `${digitalTwinUrl}/experiments`],
    ["Simulation run listing", `${digitalTwinUrl}/simulation-runs`],
    ["Dummy generation status", `${dummyUrl}/dummy/generation/status`],
];

for (const [name, url] of checks) {
    let response;
    try {
        response = await fetch(url);
    } catch (error) {
        throw new Error(`${name} is unavailable (${url}): ${error.message}`);
    }

    if (!response.ok) {
        throw new Error(`${name} failed (${response.status}): ${await response.text()}`);
    }

    console.log(`PASS ${name}`);
}

console.log("E2E smoke check passed.");
