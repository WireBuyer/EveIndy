import { useEffect, useState } from "react";
import {
  Anchor,
  Box,
  Button,
  Card,
  CloseButton,
  Group,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { Link, useNavigate } from "react-router";
import { ApiError, isRequestCancelled } from "../../lib/api";
import { useAuth } from "../auth/auth";
import PlanForm from "./PlanForm";
import { deletePlan, getPlans, type PlanSummary } from "./plansApi";

function UserPlans() {
  const [plans, setPlans] = useState<PlanSummary[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [creating, setCreating] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();

    getPlans(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setPlans(data);
      })
      .catch((error: unknown) => {
        if (isRequestCancelled(error, controller.signal)) return;
        if (!(error instanceof ApiError)) console.error(error);
        setFailed(true);
      });

    return () => controller.abort();
  }, []);

  async function removePlan(id: string) {
    if (deletingId !== null) return;
    setDeletingId(id);
    try {
      await deletePlan(id);
      setPlans((current) => current?.filter((plan) => plan.id !== id) ?? null);
    } catch (error) {
      if (!(error instanceof ApiError)) console.error(error);
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <Stack>
      {creating ? (
        <PlanForm
          onSaved={(plan) => {
            void navigate(`/plans/${encodeURIComponent(plan.id)}/`);
          }}
          onCancel={() => setCreating(false)}
        />
      ) : (
        <Button
          onClick={() => setCreating(true)}
          style={{ alignSelf: "flex-start" }}
        >
          Add plan
        </Button>
      )}
      {failed ? (
        <Text>Could not load plans.</Text>
      ) : plans === null ? (
        <Text role="status">Loading plans...</Text>
      ) : plans.length === 0 ? (
        <Text>No plans yet.</Text>
      ) : (
        plans.map((plan) => (
          <Card key={plan.id} data-plan-id={plan.id} withBorder padding={0}>
            <Group gap={0} wrap="nowrap" align="flex-start">
              <Box
                component={Link}
                to={`/plans/${encodeURIComponent(plan.id)}/`}
                flex={1}
                miw={0}
                p="md"
                style={{ color: "inherit", textDecoration: "none" }}
              >
                <Text fw={500}>{plan.name}</Text>
                {plan.description && (
                  <Text size="sm" c="dimmed">
                    {plan.description}
                  </Text>
                )}
              </Box>
              <CloseButton
                m="xs"
                size="sm"
                aria-label={`Delete plan ${plan.name}`}
                aria-busy={deletingId === plan.id}
                disabled={deletingId !== null}
                onClick={() => {
                  void removePlan(plan.id);
                }}
              />
            </Group>
          </Card>
        ))
      )}
    </Stack>
  );
}

function PlanListPage() {
  const { user, isLoading } = useAuth();

  return (
    <Stack>
      <Anchor component={Link} to="/" w="fit-content">
        Back to home
      </Anchor>
      <Title order={1}>Plans</Title>
      {!isLoading &&
        (user ? (
          <UserPlans key={user.avatarUrl} />
        ) : (
          <Text>Sign in to view your plans.</Text>
        ))}
    </Stack>
  );
}

export default PlanListPage;
