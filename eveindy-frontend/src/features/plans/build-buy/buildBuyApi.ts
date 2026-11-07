import { apiFetch } from "../../../lib/api";

export type BuyOption = {
  blueprintID: number;
  blueprintName: string;
  buy: boolean;
};

export type BuyOptionsByDepth = Record<string, BuyOption[]>;

export async function fetchBuyOptions(
  planId: string,
  signal?: AbortSignal,
  pagePath?: string,
): Promise<BuyOptionsByDepth> {
  const response = await apiFetch(
    `/api/plans/${encodeURIComponent(planId)}/buy-options`,
    { signal },
    { pagePath },
  );

  return response.json();
}
