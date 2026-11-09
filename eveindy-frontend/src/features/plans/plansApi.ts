import { apiFetch } from "../../lib/api";

export type PlanSummary = {
  id: string;
  name: string;
  description: string | null;
};

export async function getPlans(signal: AbortSignal): Promise<PlanSummary[]> {
  const response = await apiFetch(
    "/api/plans",
    { signal },
    { redirectOnHttpError: false },
  );
  return response.json();
}

export async function createPlan(
  name: string,
  description: string,
): Promise<PlanSummary> {
  const body = new URLSearchParams({ name });
  if (description) body.set("description", description);

  const response = await apiFetch("/api/plans", { method: "POST", body });
  return response.json();
}

export async function deletePlan(id: string): Promise<void> {
  await apiFetch(`/api/plans/${encodeURIComponent(id)}`, { method: "DELETE" });
}
