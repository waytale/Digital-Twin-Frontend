import type { PreviewPoint } from "../../types/dashboard";

export type TimeSeries = {
    name: string;
    color: string;
    points: PreviewPoint[];
};

type TimeSeriesChartProps = {
    series: TimeSeries[];
    title: string;
};

function TimeSeriesChart({ series, title }: TimeSeriesChartProps) {
    const width = 760;
    const height = 300;
    const padding = 40;
    const allPoints = series.flatMap((item) => item.points);
    const maxTime = Math.max(1, ...allPoints.map((point) => point.time));

    const toCoordinate = (point: PreviewPoint) => {
        const x = padding + (point.time / maxTime) * (width - padding * 2);
        const y = height - padding - (Math.max(0, Math.min(100, point.load)) / 100)
            * (height - padding * 2);
        return `${x},${y}`;
    };

    return (
        <div className="timeseries-panel">
            <h3>{title}</h3>
            <svg className="load-chart timeseries-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label={title}>
                {[0, 25, 50, 75, 100].map((value) => {
                    const y = height - padding - (value / 100) * (height - padding * 2);
                    return (
                        <g key={value}>
                            <line x1={padding} y1={y} x2={width - padding} y2={y} className="chart-grid-line" />
                            <text x="5" y={y + 4} className="chart-axis-label">{value}%</text>
                        </g>
                    );
                })}
                {series.map((item) => (
                    <polyline
                        key={item.name}
                        points={item.points.map(toCoordinate).join(" ")}
                        fill="none"
                        className="chart-line"
                        style={{ stroke: item.color }}
                    />
                ))}
            </svg>
            <div className="chart-legend">
                {series.map((item) => (
                    <span key={item.name}>
                        <i style={{ backgroundColor: item.color }} />
                        {item.name}
                    </span>
                ))}
            </div>
        </div>
    );
}

export default TimeSeriesChart;
