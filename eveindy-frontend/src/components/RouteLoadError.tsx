import { Alert } from "@mantine/core";
import { useRouteError } from "react-router";
import { ApiError } from "../lib/api";

function RouteLoadError({ title }: { title: string }) {
  const error = useRouteError();

  if (error instanceof ApiError && error.redirected) return null;

  return (
    <Alert color="red" title={title} role="alert">
      {error instanceof Error
        ? error.message
        : "The request could not be completed."}
    </Alert>
  );
}

export default RouteLoadError;
