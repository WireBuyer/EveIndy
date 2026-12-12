import { apiFetch } from "../../../lib/api";
import type { Activity } from "../bom";

export type BuyOption = {
  blueprintID: number;
  blueprintName: string;
  activity: Activity;
  buy: boolean;
};

export type BuyOptionsByDepth = Record<string, BuyOption[]>;

// full: every print in the tree. pruned: hides prints only reachable through prints marked as buy.
export type BuyOptions = {
  full: BuyOptionsByDepth;
  pruned: BuyOptionsByDepth;
};

export async function fetchBuyOptions(
  planId: string,
  signal?: AbortSignal,
  pagePath?: string,
): Promise<BuyOptions> {
  const response = await apiFetch(
    `/api/plans/${encodeURIComponent(planId)}/buy-options`,
    { signal },
    { pagePath },
  );

  return response.json();
}
