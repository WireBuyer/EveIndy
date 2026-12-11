import { apiFetch } from "../../../lib/api";
import type { Activity } from "../bom";

export type BuyOption = {
  blueprintID: number;
  blueprintName: string;
  activity: Activity;
  buy: boolean;
};

export type BuyOptionsByDepth = Record<string, BuyOption[]>;

export async function fetchBuyOptions(
  planId: string,
  pruned = false,
  signal?: AbortSignal,
  pagePath?: string,
): Promise<BuyOptionsByDepth> {
  const response = await apiFetch(
    `/api/plans/${encodeURIComponent(planId)}/buy-options?pruned=${pruned}`,
    { signal },
    { pagePath },
  );

  return response.json();
}
