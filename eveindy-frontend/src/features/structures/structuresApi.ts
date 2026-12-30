import type { ComboboxData } from "@mantine/core";
import { apiFetch } from "../../lib/api";

// structure types a user can pick, with reaction structures grouped separately
export const STRUCTURE_TYPE_OPTIONS: ComboboxData = [
  "Station",
  "Raitaru",
  "Azbel",
  "Sotiyo",
  {
    group: "Reactions",
    items: ["Athanor", "Tatara"],
  },
];

export type StructureSummary = {
  id: string;
  name: string;
};

export type StructureSettings = {
  name: string;
  structureName: string;
  systemName: string | null;
  taxRate: number;
  rigNames: string[];
};

export type Structure = StructureSummary & StructureSettings;

export async function getStructures(
  signal?: AbortSignal,
  pagePath?: string,
): Promise<StructureSummary[]> {
  const response = await apiFetch("/api/structures", { signal }, { pagePath });
  return response.json();
}

export async function getStructure(
  id: string,
  signal: AbortSignal,
  pagePath: string,
): Promise<Structure> {
  const response = await apiFetch(
    `/api/structures/${encodeURIComponent(id)}`,
    { signal },
    { pagePath },
  );
  return response.json();
}

export async function saveStructure(
  settings: StructureSettings,
  id?: string,
): Promise<Structure> {
  const response = await apiFetch(
    id ? `/api/structures/${encodeURIComponent(id)}` : "/api/structures",
    {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(settings),
    },
  );
  return response.json();
}

export async function deleteStructure(id: string): Promise<void> {
  await apiFetch(`/api/structures/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
}
