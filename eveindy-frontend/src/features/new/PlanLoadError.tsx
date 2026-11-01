import { Alert, Button, Stack } from "@mantine/core";
import { useRevalidator } from "react-router";

function PlanLoadError() {
  const revalidator = useRevalidator();

  return (
    <Stack gap="sm">
      <Alert color="red" title="Could not load this plan" role="alert">
        Please try again.
      </Alert>
      <Button
        variant="light"
        onClick={() => revalidator.revalidate()}
        loading={revalidator.state === "loading"}
      >
        Retry
      </Button>
    </Stack>
  );
}

export default PlanLoadError;
