import type { LoaderFunctionArgs } from "react-router";
import { apiFetch } from "../../../lib/api";

type RootBlueprint = {
  blueprintID: number;
  blueprintName: string;
};

export type PlanResponse = {
  rootPrints: RootBlueprint[];
};

export async function loadPlan({
  params,
  request,
}: LoaderFunctionArgs): Promise<PlanResponse> {
  const response = await apiFetch(
    `/api/plans/${encodeURIComponent(params.planId!)}`,
    {
      signal: request.signal,
    },
    { pagePath: new URL(request.url).pathname },
  );

  return response.json();
}
