import { Paper, Select, Stack, Text, Title } from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import type { BomResponse } from "../bom";

function PricesPage() {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const sold = bom.builds[0] ?? [];
  const bought = bom.shoppingList;

  return (
    <Stack gap="lg">
      <Title order={2} size="h4">
        Prices
      </Title>
      {/* TODO: load the user's pricing profiles */}
      <Select
        label="Pricing profile"
        data={["Sample profile"]}
        defaultValue="Sample profile"
        allowDeselect={false}
        maw={320}
      />
      <Paper withBorder p="md" radius="sm">
        <Title order={3} size="h5" mb="sm">
          Sell
        </Title>
        {sold.map((build) => (
          <Text key={build.blueprintID}>{build.productName}</Text>
        ))}
      </Paper>
      <Paper withBorder p="md" radius="sm">
        <Title order={3} size="h5" mb="sm">
          Buy
        </Title>
        {bought.map((material) => (
          <Text key={material.materialTypeID}>{material.materialName}</Text>
        ))}
      </Paper>
    </Stack>
  );
}

export default PricesPage;
