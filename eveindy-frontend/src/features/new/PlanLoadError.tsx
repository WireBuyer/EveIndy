import { Alert } from "@mantine/core";
import { useRouteError } from "react-router";
import { ApiError } from "../../lib/api";

function PlanLoadError() {
  const error = useRouteError();

  if (error instanceof ApiError && error.redirected) return null;

  return (
    <Alert color="red" title="Could not load this plan" role="alert">
      {error instanceof ApiError
        ? error.message
        : "The request could not be completed."}
    </Alert>
  );
}

export default PlanLoadError;
