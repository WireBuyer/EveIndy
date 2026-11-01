import { useEffect, useState } from "react";
import { Card, Stack, Text } from "@mantine/core";
import { useNavigate } from "react-router";
import { apiFetch } from "../../lib/api";
import { useAuth } from "../auth/auth";

type Plan = {
  id: string;
  name: string;
  description: string | null;
};

function UserPlans() {
  const [plans, setPlans] = useState<Plan[] | null>(null);
  const [failed, setFailed] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();

    async function loadPlans() {
      try {
        const response = await apiFetch(
          "/api/plan",
          { signal: controller.signal },
          { redirectOnHttpError: false },
        );
        const data: Plan[] = await response.json();
        if (!controller.signal.aborted) setPlans(data);
      } catch {
        if (!controller.signal.aborted) setFailed(true);
      }
    }

    void loadPlans();
    return () => controller.abort();
  }, []);

  if (failed) return <Text>Could not load plans.</Text>;
  if (plans === null) return <Text role="status">Loading plans...</Text>;
  if (plans.length === 0) return <Text>No plans yet.</Text>;

  return (
    <>
      {plans.map((plan) => (
        <Card
          key={plan.id}
          component="button"
          type="button"
          data-plan-id={plan.id}
          withBorder
          onClick={() => navigate(`/plan/${encodeURIComponent(plan.id)}/`)}
          style={{ cursor: "pointer", textAlign: "left" }}
        >
          <Text fw={500}>{plan.name}</Text>
          <Text>{plan.description}</Text>
        </Card>
      ))}
    </>
  );
}

function PlanListPage() {
  const { user, isLoading } = useAuth();

  return (
    <Stack>
      <Text>list of plans</Text>
      {isLoading ? (
        <Text role="status">Checking login status...</Text>
      ) : user ? (
        <UserPlans key={user.avatarUrl} />
      ) : (
        <Text>Sign in to view your plans.</Text>
      )}
    </Stack>
  );
}

export default PlanListPage;
