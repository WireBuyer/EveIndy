import { Alert } from "@mantine/core";
import { useRouteError } from "react-router";
import { ApiError } from "../lib/api";

const statusMessages: Record<number, string> = {
  401: "Sign in to view this page.",
  404: "Not found.",
  503: "Game data is still loading from EVE's servers. Try again in a minute.",
};

function errorMessage(error: unknown) {
  if (error instanceof ApiError && statusMessages[error.status]) {
    return statusMessages[error.status];
  }
  return error instanceof Error
    ? error.message
    : "The request could not be completed.";
}

function RouteLoadError({ title }: { title: string }) {
  const error = useRouteError();
  // 503 is temporary, so it's a warning rather than an error
  const temporary = error instanceof ApiError && error.status === 503;

  return (
    <Alert color={temporary ? "yellow" : "red"} title={title} role="alert">
      {errorMessage(error)}
    </Alert>
  );
}

export default RouteLoadError;
