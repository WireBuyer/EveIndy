import type { LoaderFunctionArgs } from "react-router";
import { apiFetch } from "../../lib/api";

// Plan settings shared by every plan page.
export type Plan = {
  defaultManufacturingStructureId: string | null;
  defaultReactionStructureId: string | null;
  pricingProfileId: string | null;
};

export async function loadPlan({
  params,
  request,
}: LoaderFunctionArgs): Promise<Plan> {
  const response = await apiFetch(
    `/api/plans/${encodeURIComponent(params.planId!)}`,
    { signal: request.signal },
    { pagePath: new URL(request.url).pathname },
  );

  return response.json();
}
