import type { LoaderFunctionArgs } from "react-router";
import { apiFetch } from "../../../lib/api";
import {
  getStructures,
  type StructureSummary,
} from "../../structures/structuresApi";

type PlanResponse = {
  defaultManufacturingStructureId: string | null;
  defaultReactionStructureId: string | null;
  pricingProfileId: string | null;
};

export type PlanEditorData = {
  plan: PlanResponse;
  structures: StructureSummary[];
};

export async function loadPlanEditor({
  params,
  request,
}: LoaderFunctionArgs): Promise<PlanEditorData> {
  const pagePath = new URL(request.url).pathname;
  const [response, structures] = await Promise.all([
    apiFetch(
      `/api/plans/${encodeURIComponent(params.planId!)}`,
      { signal: request.signal },
      { pagePath },
    ),
    getStructures(request.signal, pagePath),
  ]);
  return { plan: await response.json(), structures };
}
