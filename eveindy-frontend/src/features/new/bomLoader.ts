import type { LoaderFunctionArgs } from "react-router";
import type { BomResponse } from "../plans/bom";

export async function loadBom({
  params,
}: LoaderFunctionArgs): Promise<BomResponse> {
  const response = await fetch(
    `/api/calculate?planId=${encodeURIComponent(params.planId!)}`,
    {
      credentials: "include",
    },
  );

  if (response.ok) {
    return await response.json();
  } else {
    console.log("error");
    return { builds: {}, shoppingList: [] };
  }
}
