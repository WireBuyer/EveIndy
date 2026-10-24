import type { BomNodeDto } from "./bom";

export type SettingsField = "me" | "te" | "runs" | "prints";
export type PendingSettings = {
  blueprintID: number;
  me: number | string;
  te: number | string;
  prints: number | string;
  runs?: number | string;
};
export type RootUpdates = Record<number, PendingSettings>;
export type PrintOverrides = Record<number, Omit<PendingSettings, "runs">>;

export function getSettingsError(field: SettingsField, value: number | string) {
  if (typeof value !== "number" || !Number.isSafeInteger(value)) {
    return "Enter a whole number";
  }
  if (field === "me" && (value < 0 || value > 10)) return "Use 0-10";
  if (field === "te" && (value < 0 || value > 20 || value % 2 !== 0)) {
    return "Use an even number from 0-20";
  }
  if ((field === "runs" || field === "prints") && value < 1) {
    return "Use at least 1";
  }
}

export function editBuildSetting(
  pending: RootUpdates,
  layer: number,
  build: BomNodeDto,
  field: SettingsField,
  value: number | string,
): RootUpdates {
  if (layer !== 0 && field === "runs") return pending;
  const { blueprintID, me, te, prints } = build;
  const changes = { ...pending };
  const original: PendingSettings = {
    blueprintID, me, te, prints,
    ...(layer === 0 ? { runs: build.runs } : {}),
  };
  const settings: PendingSettings = {
    ...(changes[blueprintID] ?? original),
    [field]: value,
  };
  const changed = (["me", "te", "runs", "prints"] as const).some(
    (key) => settings[key] !== undefined && settings[key] !== build[key],
  );
  if (changed) changes[blueprintID] = settings;
  else delete changes[blueprintID];
  return changes;
}
