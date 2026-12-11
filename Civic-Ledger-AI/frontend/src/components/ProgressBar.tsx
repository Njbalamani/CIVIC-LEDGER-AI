import { cx } from "../lib/format";

export function ProgressBar({
  value,
  max = 100,
  showLabel = false,
  className,
}: {
  value: number;
  max?: number;
  showLabel?: boolean;
  className?: string;
}) {
  const safeMax = max <= 0 ? 100 : max;
  const raw = (value / safeMax) * 100;
  const width = Math.max(0, Math.min(100, raw));
  const tone = raw > 100 ? "danger" : raw > 85 ? "warning" : "accent";
  return (
    <div className={cx("progress-wrap", className)}>
      <div
        className="progress-track"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(baseClamp(raw))}
      >
        <div className={cx("progress-fill", `progress-${tone}`)} style={{ width: `${width}%` }} />
      </div>
      {showLabel && <span className="progress-label">{raw.toFixed(1)}%</span>}
    </div>
  );
}

function baseClamp(raw: number): number {
  return Math.max(0, Math.min(100, raw));
}
