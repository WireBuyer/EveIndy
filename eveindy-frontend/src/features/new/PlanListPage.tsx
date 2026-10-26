import { useEffect, useState } from "react";
import { Card, Stack, Text } from "@mantine/core";
import { useNavigate } from "react-router";

type Plan = {
  id: string;
  name: string;
  description: string | null;
};

function PlanListPage() {
  const [plans, setPlans] = useState<Plan[]>([]);
  const navigate = useNavigate();

  useEffect(() => {
    async function loadPlans() {
      const response = await fetch("/api/plan", { credentials: "include" });
      if (response.ok) {
        const data = await response.json();
        console.log(data);
        setPlans(data);
      } else {
        console.log("error");
      }
    }

    void loadPlans();
  }, []);

  return (
    <Stack>
      <Text>list of plans</Text>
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
    </Stack>
  );
}

export default PlanListPage;
