import { useEffect, useState } from "react";
import type { PreviewPoint } from "../../types/dashboard";

type LoadPreviewChartProps = {
    points: PreviewPoint[];
};

function LoadPreviewChart({ points }: LoadPreviewChartProps) {
    const [isZoomed, setIsZoomed] = useState(false);

    useEffect(() => {
        const handleEscape = (event: KeyboardEvent) => {
            if (event.key === "Escape") {
                setIsZoomed(false);
            }
        };

        window.addEventListener("keydown", handleEscape);

        return () => {
            window.removeEventListener("keydown", handleEscape);
        };
    }, []);

    return (
        <>
            <button
                type="button"
                className="chart-preview-button"
                onClick={() => setIsZoomed(true)}
                aria-label="Zoom in on chart"
            >
                <LoadChartSvg points={points} />

                <span className="chart-zoom-hint">
          Click to zoom
        </span>
            </button>

            {isZoomed && (
                <div
                    className="chart-modal-backdrop"
                    onClick={() => setIsZoomed(false)}
                >
                    <section
                        className="chart-modal"
                        onClick={(event) => event.stopPropagation()}
                        role="dialog"
                        aria-modal="true"
                        aria-label="Zoomed load chart"
                    >
                        <div className="chart-modal-header">
                            <div>
                                <span className="section-label">CHART PREVIEW</span>
                                <h3>Zoomed load profile</h3>
                            </div>

                            <button
                                type="button"
                                className="chart-close-button"
                                onClick={() => setIsZoomed(false)}
                                aria-label="Close chart"
                            >
                                ×
                            </button>
                        </div>

                        <div className="chart-modal-content">
                            <LoadChartSvg points={points} />
                        </div>

                        <p className="chart-modal-help">
                            Close by clicking the background or pressing Esc.
                        </p>
                    </section>
                </div>
            )}
        </>
    );
}

function LoadChartSvg({
                          points,
                      }: {
    points: PreviewPoint[];
}) {
    const width = 700;
    const height = 280;
    const padding = 35;

    const coordinates = points.map((point, index) => {
        const x =
            padding +
            (index / Math.max(1, points.length - 1)) *
            (width - padding * 2);

        const y =
            height -
            padding -
            (point.load / 100) * (height - padding * 2);

        return `${x},${y}`;
    });

    return (
        <svg
            className="load-chart"
            viewBox={`0 0 ${width} ${height}`}
            role="img"
            aria-label="Load profile preview"
        >
            {[0, 25, 50, 75, 100].map((value) => {
                const y =
                    height -
                    padding -
                    (value / 100) * (height - padding * 2);

                return (
                    <g key={value}>
                        <line
                            x1={padding}
                            y1={y}
                            x2={width - padding}
                            y2={y}
                            className="chart-grid-line"
                        />

                        <text
                            x="5"
                            y={y + 4}
                            className="chart-axis-label"
                        >
                            {value}%
                        </text>
                    </g>
                );
            })}

            <polyline
                points={coordinates.join(" ")}
                className="chart-line"
                fill="none"
            />
        </svg>
    );
}

export default LoadPreviewChart;