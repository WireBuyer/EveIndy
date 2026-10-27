import type { LoaderFunctionArgs } from "react-router";

type RootBlueprint = {
  blueprintID: number;
  blueprintName: string;
};

export type PlanResponse = {
  rootPrints: RootBlueprint[];
};

export async function loadPlan({
  params,
}: LoaderFunctionArgs): Promise<PlanResponse> {
  const response = await fetch(
    `/api/plan/${encodeURIComponent(params.planId!)}`,
    {
      credentials: "include",
    },
  );

  if (response.ok) {
    return await response.json();
  } else {
    console.log("error");
    return { rootPrints: [] };
  }
}
