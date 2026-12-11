import { cx } from "../lib/format";

const positive = new Set([
  "APPROVED",
  "PAID",
  "COMPLETED",
  "RESOLVED",
  "PUBLISHED",
  "ACTIVE",
  "QUALIFIED",
  "CONFIRMED",
]);
const warning = new Set([
  "PENDING",
  "PENDING_APPROVAL",
  "PENDING_RESPONSE",
  "UNDER_REVIEW",
  "UNDER_EVALUATION",
  "IN_PROGRESS",
  "PLANNED",
  "DRAFT",
  "REVIEW",
  "MEDIUM",
  "LIMITED_COMPETITION",
  "COST_OVERRUN",
  "SCHEDULED",
]);
const danger = new Set([
  "REJECTED",
  "CRITICAL",
  "HIGH",
  "FAILED",
  "TERMINATED",
  "SUSPENDED",
  "CANCELLED",
  "DISQUALIFIED",
  "NO_BIDS_RECORDED",
  "SINGLE_BID",
  "DIRECT_AWARD",
  "OVER_BUDGET",
]);
const info = new Set([
  "INFO",
  "AWARDED",
  "CONTRACTED",
  "EVALUATED",
  "TECHNICALLY_QUALIFIED",
  "OPEN",
  "ESCALATED",
  "REVISED",
]);

export function badgeTone(value: string | null | undefined): string {
  if (!value) return "neutral";
  const normalized = value.toUpperCase().replace(/\s+/g, "_");
  if (danger.has(normalized)) return "danger";
  if (warning.has(normalized)) return "warning";
  if (positive.has(normalized)) return "positive";
  if (info.has(normalized)) return "info";
  return "neutral";
}

export function Badge({ value, className }: { value: string; className?: string }) {
  const label = value.replace(/_/g, " ");
  return <span className={cx("badge", `badge-${badgeTone(value)}`, className)}>{label}</span>;
}
