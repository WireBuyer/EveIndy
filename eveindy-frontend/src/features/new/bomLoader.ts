import type { LoaderFunctionArgs } from "react-router";
import { ApiError, apiFetch } from "../../lib/api";
import type { BomResponse } from "../plans/bom";

export async function loadBom({
  params,
  request,
}: LoaderFunctionArgs): Promise<BomResponse> {
  try {
    const response = await apiFetch(
      `/api/calculate?planId=${encodeURIComponent(params.planId!)}`,
      { signal: request.signal },
      {
        pagePath: new URL(request.url).pathname,
        redirectOnHttpError: false,
      },
    );

    return await response.json();
  } catch (error) {
    if (error instanceof ApiError && [401, 403, 404].includes(error.status)) {
      window.location.replace("/plan/");
    }
    throw error;
  }
}
