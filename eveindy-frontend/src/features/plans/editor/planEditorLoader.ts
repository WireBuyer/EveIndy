import type { LoaderFunctionArgs } from "react-router";
import {
  getStructures,
  type StructureSummary,
} from "../../structures/structuresApi";

// The plan itself comes from the parent "plan" route; see ../planLoader.ts.
export type PlanEditorData = {
  structures: StructureSummary[];
};

export async function loadPlanEditor({
  request,
}: LoaderFunctionArgs): Promise<PlanEditorData> {
  const structures = await getStructures(
    request.signal,
    new URL(request.url).pathname,
  );
  return { structures };
}
