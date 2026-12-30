import { apiFetch } from "../../lib/api";

export type BlueprintOption = {
  blueprintID: number;
  blueprintName: string;
};

// the lists never change, so fetch each one once and share it across pages
const cache = new Map<boolean, Promise<BlueprintOption[]>>();

export function getBlueprints(
  researchableOnly = false,
): Promise<BlueprintOption[]> {
  let blueprints = cache.get(researchableOnly);
  if (!blueprints) {
    const query = researchableOnly ? "?researchableOnly=true" : "";
    blueprints = apiFetch(
      `/api/blueprints${query}`,
      {},
      { redirectOnHttpError: false },
    )
      .then((response) => response.json())
      .catch((error) => {
        // forget the failed request so the next visit retries
        cache.delete(researchableOnly);
        throw error;
      });
    cache.set(researchableOnly, blueprints);
  }
  return blueprints;
}
