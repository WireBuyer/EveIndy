import {
  getBlueprints,
  type BlueprintOption,
} from "../blueprints/blueprintsApi";

// structures are loaded by the page, since only it knows whether the user is signed in
export type ResearchData = {
  blueprints: BlueprintOption[];
};

export async function loadResearch(): Promise<ResearchData> {
  return { blueprints: await getBlueprints(true) };
}
