# Digital Twin Frontend – Setup Guide

A React + TypeScript + Vite web interface for controlling the **Digital Twin App** and the **Dummy App**
(configuring virtual machines and load profiles, saving experiments, starting predictions and simulations,
and displaying results).

---

## 1. Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| Node.js | **20.19+** or **22.12+** | Vite 8 and ESLint 10 do not run on older versions. Check with `node -v` |
| npm | installed with Node.js | Check with `npm -v` |

The frontend starts on its own, but the two backends are required for working data:

| Service | Port | How to start |
|---------|------|--------------|
| Digital Twin App (Spring Boot, Java 21) | `8080` | `hu.digital_twin.StartApplication` |
| Dummy App (Spring Boot, Java 21) | `8082` | `com.dummyapp.DummyApplication` |

> Backend setup (Python virtual environment, DISSECT-CF-Fog Maven dependency) is described in
> `digital-twin-app/README.md`.

---

## 2. Installation

```bash
cd digital-twin-frontend
npm install
```

Since a `package-lock.json` is present, you can also use `npm ci` to install the exact locked versions.

---

## 3. Running in development mode

1. Start the **Digital Twin App** (port `8080`).
2. Start the **Dummy App** (port `8082`).
3. Start the frontend:

   ```bash
   npm run dev
   ```

4. Open in the browser: **http://localhost:5173**

### Usage workflow (order matters)

1. Configure the virtual machines, load profiles and the scenario duration on the dashboard.
2. Click **Start data generation** and wait until the status becomes **COMPLETED**.
   The Dummy App sends the generated `UPDATE` messages to the Digital Twin App, which stores them
   in its database (`default` tenant → `src/main/resources/db/default.db`).
3. Only after that, run **prediction** and/or **future behaviour**.

> **Important:** *Run future behaviour* (and prediction) first runs the prediction script, which reads
> the **most recent** `basedOnLast × 12 × <number of VMs>` load samples from the database
> (12 samples per minute at the default 5-second interval). If there are fewer samples, the request fails with
> `Not enough data: found X samples, but Y are required.`
>
> The samples are **not filtered by experiment**: if older data from a previous generation is still in the
> database, it may be used (alone or mixed with new data). For results that belong to the current
> configuration, always run a full data generation right before running future behaviour.

### Proxy configuration (`vite.config.ts`)

The frontend calls relative paths, which the Vite dev server forwards to the backends,
so no CORS configuration is needed:

| Frontend path | Target | Rewrite |
|---------------|--------|---------|
| `/api/*` | `http://localhost:8080` | the `/api` prefix is stripped (e.g. `/api/experiments` → `/experiments`) |
| `/dummy/*` | `http://localhost:8082` | no rewrite (e.g. `/dummy/generation/status`) |

If a backend runs on a different port, change the corresponding `target` value in `vite.config.ts`.

---

## 4. Available scripts

| Command | Description |
|---------|-------------|
| `npm run dev` | Starts the dev server with hot reload (default: `http://localhost:5173`) |
| `npm run build` | TypeScript type check (`tsc -b`), then production build into `dist/` |
| `npm run preview` | Serves the `dist/` folder locally (default: `http://localhost:4173`) |
| `npm run lint` | Runs ESLint |

> **Important:** the `/api` and `/dummy` proxies are only active during `npm run dev` (they are defined
> under `server.proxy`). For `npm run preview` or a production deployment, the same forwarding rules
> must be configured on the server (e.g. an Nginx reverse proxy).

---

## 5. Quick check (smoke test)

`scripts/e2e-smoke.mjs` checks whether the backends are reachable. With the backends **running**:

```bash
node scripts/e2e-smoke.mjs
```

Endpoints checked:

- `GET http://localhost:8080/simulator/integrity-check`
- `GET http://localhost:8080/experiments`
- `GET http://localhost:8080/simulation-runs`
- `GET http://localhost:8082/dummy/generation/status`

Other addresses can be set via environment variables:

```bash
DIGITAL_TWIN_URL=http://localhost:8080 DUMMY_URL=http://localhost:8082 node scripts/e2e-smoke.mjs
```

A successful run ends with: `E2E smoke check passed.`

---

## 6. Project structure

```
digital-twin-frontend/
├── index.html                  # HTML entry point
├── vite.config.ts              # Vite + proxy configuration
├── scripts/
│   └── e2e-smoke.mjs           # Backend availability check
└── src/
    ├── main.tsx                # React entry point
    ├── App.tsx / App.css       # Root component and styles
    ├── api/simulatorApi.ts     # Backend calls (Digital Twin App, Dummy App)
    ├── pages/DashboardPage.tsx # Main dashboard
    ├── components/
    │   ├── load-scenarios/     # Load profile form and charts
    │   └── virtual-machines/   # VM card
    ├── language/               # Localization (translations, context)
    └── types/dashboard.ts      # Shared types
```

---

## 7. Troubleshooting

| Problem | Cause / Solution |
|---------|------------------|
| `Backend request failed: 500` or `ECONNREFUSED` in the terminal | The Digital Twin App is not running on port `8080`. |
| `The Dummy App may not be running on port 8082.` | The Dummy App is not running on port `8082`. |
| Vite fails to start with a version error | Node.js is too old – upgrade to 20.19+ or 22.12+. |
| Port `5173` is already in use | Vite automatically picks the next free port; the actual URL is printed in the terminal. |
| `npm run lint` reports errors in `DashboardPage.tsx` | There are currently 2 known `react-hooks/preserve-manual-memoization` errors. They do not affect building or running the app. |
