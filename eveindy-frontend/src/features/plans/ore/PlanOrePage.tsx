import { Paper, Stack, Title } from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import type { BomResponse } from "../bom";
import MaterialRequirements from "../../ore-calculator/MaterialRequirements";
import OreCalculator from "../../ore-calculator/OreCalculator";
import { createMineralRequirements } from "../../ore-calculator/mineralRequirements";

export default function PlanOrePage() {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const requirements = createMineralRequirements(bom.shoppingList);
  // TODO: read this from the plan once it stores it
  const structure = "tatara";

  return (
    <Stack gap="lg">
      <Paper withBorder p="md" radius="sm">
        <Stack gap="sm">
          <Title order={2} size="h4">
            Mineral requirements
          </Title>
          <MaterialRequirements requirements={requirements} readOnly />
        </Stack>
      </Paper>
      <OreCalculator requirements={requirements} structure={structure} />
    </Stack>
  );
}
