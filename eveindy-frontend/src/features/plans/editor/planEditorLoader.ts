import type { LoaderFunctionArgs } from "react-router";
import {
  getStructures,
  type StructureSummary,
} from "../../structures/structuresApi";
import {
  getBlueprints,
  type BlueprintOption,
} from "../../blueprints/blueprintsApi";

// The plan itself comes from the parent "plan" route; see ../planLoader.ts.
export type PlanEditorData = {
  structures: StructureSummary[];
  blueprints: BlueprintOption[];
};

export async function loadPlanEditor({
  request,
}: LoaderFunctionArgs): Promise<PlanEditorData> {
  const [structures, blueprints] = await Promise.all([
    getStructures(request.signal, new URL(request.url).pathname),
    getBlueprints(),
  ]);
  return { structures, blueprints };
}
