import type { LoaderFunctionArgs } from "react-router";
import { apiFetch } from "../../lib/api";
import type { BomResponse } from "../plans/bom";

export async function loadBom({
  params,
  request,
}: LoaderFunctionArgs): Promise<BomResponse> {
  const response = await apiFetch(
    `/api/calculate?planId=${encodeURIComponent(params.planId!)}`,
    {
      signal: request.signal,
    },
    { pagePath: new URL(request.url).pathname },
  );

  return response.json();
}
