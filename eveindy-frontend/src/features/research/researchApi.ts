import { apiFetch } from "../../lib/api";

export type ResearchLevels = {
  meCurrent: number;
  meTarget: number;
  teCurrent: number;
  teTarget: number;
};

export type ResearchRequest = ResearchLevels & { blueprintID: number };

export async function calculateResearch(
  request: ResearchRequest,
  // TODO: replace this with the proper shape once done
): Promise<unknown> {
  const response = await apiFetch("/api/research", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
  });
  return response.json();
}
