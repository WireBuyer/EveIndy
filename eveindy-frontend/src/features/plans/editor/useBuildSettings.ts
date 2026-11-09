import { useState } from "react";
import { useRevalidator } from "react-router";
import { ApiError, apiFetch } from "../../../lib/api";
import type { BomNodeDto, BomResponse } from "../bom";

export const buildSettingFields = [
  { field: "me", label: "ME", min: 0, max: 10, step: 1 },
  { field: "te", label: "TE", min: 0, max: 20, step: 2 },
  { field: "runs", label: "Runs/print", min: 1, max: 999, step: 1 },
  { field: "prints", label: "Prints", min: 1, max: 999, step: 1 },
] as const;

export type BuildSettingField = (typeof buildSettingFields)[number]["field"];
type Settings = Pick<BomNodeDto, "blueprintID" | "me" | "te" | "prints"> & {
  runs?: number;
};
export type EditableBuild = BomNodeDto & {
  errors: Partial<Record<BuildSettingField, string>>;
  changedFields: BuildSettingField[];
};

function validateSettings(draft: Settings | undefined) {
  const errors: Partial<Record<BuildSettingField, string>> = {};
  if (!draft) return errors;

  for (const { field, min, max } of buildSettingFields) {
    const value = draft[field];
    if (value === undefined) continue;
    if (!Number.isSafeInteger(value)) {
      errors[field] = "Use an integer";
    } else if (value < min || value > max) {
      errors[field] = `${min}–${max}`;
    } else if (field === "te" && value % 2 !== 0) {
      errors[field] = "Must be even";
    }
  }
  return errors;
}

export function useBuildSettings(planId: string, baseline: BomResponse) {
  const revalidator = useRevalidator();
  const [rootUpdates, setRootUpdates] = useState(new Map<number, Settings>());
  const [childUpdates, setChildUpdates] = useState(new Map<number, Settings>());
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const originalRoots = new Map<number, BomNodeDto>();
  const originalChildren = new Map<number, BomNodeDto>();
  const layers: Record<number, EditableBuild[]> = {};
  let hasErrors = false;
  for (const [layer, builds] of Object.entries(baseline.builds)) {
    const [originals, updates] =
      layer === "0"
        ? [originalRoots, rootUpdates]
        : [originalChildren, childUpdates];
    layers[Number(layer)] = builds.map((build) => {
      originals.set(build.blueprintID, build);
      const draft = updates.get(build.blueprintID);
      const errors = validateSettings(draft);
      if (Object.keys(errors).length > 0) hasErrors = true;
      const changedFields: BuildSettingField[] = [];
      if (draft) {
        for (const { field } of buildSettingFields) {
          const value = draft[field];

          if (value !== undefined && value !== build[field]) {
            changedFields.push(field);
          }
        }
      }

      return {
        ...build,
        ...draft,
        errors,
        changedFields,
      };
    });
  }

  const pendingCount = rootUpdates.size + childUpdates.size;
  const canSave = pendingCount > 0 && !hasErrors && !saving;

  function updateSettings(next: Settings) {
    if (saving) return;
    const blueprintID = next.blueprintID;
    const root = originalRoots.get(blueprintID);
    const build = root ?? originalChildren.get(blueprintID);
    if (!build) return;

    const setUpdates = root ? setRootUpdates : setChildUpdates;
    setUpdates((previous) => {
      const updates = new Map(previous);
      if (
        next.me === build.me &&
        next.te === build.te &&
        next.prints === build.prints &&
        (!root || next.runs === build.runs)
      ) {
        updates.delete(blueprintID);
      } else {
        updates.set(blueprintID, next);
      }
      return updates;
    });
    setError(null);
  }

  function discard() {
    if (saving) return;
    setRootUpdates(new Map());
    setChildUpdates(new Map());
    setError(null);
  }

  async function save() {
    if (!canSave) return;
    setSaving(true);
    setError(null);

    try {
      await apiFetch(
        `/api/plans/${encodeURIComponent(planId)}/print-settings`,
        {
          method: "PATCH",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            roots: [...rootUpdates.values()].map((settings) => ({
              ...settings,
              structureId:
                originalRoots.get(settings.blueprintID)?.structureOverrideId ??
                null,
            })),
            children: [...childUpdates.values()].map((settings) => ({
              ...settings,
              structureId:
                originalChildren.get(settings.blueprintID)
                  ?.structureOverrideId ?? null,
            })),
          }),
        },
      );
      await revalidator.revalidate();
      setRootUpdates(new Map());
      setChildUpdates(new Map());
    } catch (error) {
      if (error instanceof ApiError && error.redirected) {
        return;
      }
      setError(
        error instanceof Error
          ? error.message
          : "Could not save your settings. Please try again.",
      );
    } finally {
      setSaving(false);
    }
  }

  return {
    layers,
    updateSettings,
    pendingCount,
    status: {
      saving,
      error,
      canSave,
      hasErrors,
    },
    save,
    discard,
  };
}
