import type { LoaderFunctionArgs } from "react-router";

export function loadBuildBuy({ params }: LoaderFunctionArgs) {
  console.log(
    `Called build/buy with plan id ${params.planId} at: ${new Date().toLocaleTimeString("en-CA", { hour12: false, hour: "2-digit", minute: "2-digit", second: "2-digit" })}`,
  );
  return { components: [] };
}
