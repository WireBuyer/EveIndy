import type { LoaderFunctionArgs } from "react-router";
import { getStructure } from "./structuresApi";

export function loadStructure({ params, request }: LoaderFunctionArgs) {
  return getStructure(
    params.structureId!,
    request.signal,
    new URL(request.url).pathname,
  );
}
