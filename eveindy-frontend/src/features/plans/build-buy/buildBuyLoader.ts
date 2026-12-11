import type { LoaderFunctionArgs } from "react-router";
import { ApiError, isRequestCancelled } from "../../../lib/api";
import { fetchBuyOptions, type BuyOptionsByDepth } from "./buildBuyApi";

export type BuildBuyLoaderData = {
  planId: string;
  options: BuyOptionsByDepth;
  error: string | null;
};

export async function loadBuildBuy({
  params,
  request,
}: LoaderFunctionArgs): Promise<BuildBuyLoaderData> {
  const planId = params.planId!;
  try {
    const options = await fetchBuyOptions(
      planId,
      true,
      request.signal,
      new URL(request.url).pathname,
    );
    return { planId, options, error: null };
  } catch (error) {
    if (
      isRequestCancelled(error, request.signal) ||
      (error instanceof ApiError && error.redirected)
    ) {
      throw error;
    }
    return {
      planId,
      options: {},
      error:
        error instanceof Error
          ? error.message
          : "Could not load build / buy options. Please try again.",
    };
  }
}
