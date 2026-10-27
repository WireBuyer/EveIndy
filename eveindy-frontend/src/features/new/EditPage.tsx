import { useRouteLoaderData } from "react-router";
import {
  Box,
  Card,
  Group,
  NumberInput,
  SimpleGrid,
  Stack,
  Tabs,
  Text,
  Title,
} from "@mantine/core";
import type { BomResponse, BomNodeDto } from "../plans/bom";
import { formatDuration } from "./formatDuration";

function BuildCard({ build, layer }: { build: BomNodeDto; layer: number }) {
  const settings = [
    { field: "me", label: "ME", min: 0, max: 10, step: 1 },
    { field: "te", label: "TE", min: 0, max: 20, step: 2 },
    { field: "runs", label: "Runs/print", min: 1, max: 999, step: 1 },
    { field: "prints", label: "Prints", min: 1, max: 999, step: 1 },
  ] as const;
  const details = [
    { label: "Required", value: build.requiredQuantity },
    { label: "Produced", value: build.producedQuantity },
    { label: "Time/print", value: formatDuration(build.timePerPrint) },
  ];

  return (
    <Card withBorder padding="xs" radius="sm">
      <Stack gap="xs">
        <Box>
          <Text size="sm" fw={600} truncate title={build.productName}>
            {build.productName}
          </Text>
          <Text size="xs" c="dimmed" truncate title={build.blueprintName}>
            {build.blueprintName}
          </Text>
        </Box>
        <Group gap={6} align="flex-start">
          {settings
            .filter(
              ({ field }) =>
                build.activityID === 1 || (field !== "me" && field !== "te"),
            )
            .map(({ field, label, min, max, step }) => (
              <NumberInput
                key={field}
                label={label}
                defaultValue={build[field]}
                onChangeCapture={(event) => {
                  if (Number(event.currentTarget.value) > max) {
                    event.currentTarget.value = String(max);
                  }
                }}
                min={min}
                max={max}
                step={step}
                readOnly={field === "runs" && layer !== 0}
                hideControls={field === "runs" && layer !== 0}
                allowDecimal={false}
                allowNegative={false}
                size="xs"
                w={64}
                styles={{ label: { fontSize: 11, fontWeight: 400 } }}
              />
            ))}
        </Group>
        <Group gap="md" wrap="nowrap">
          {details.map(({ label, value }) => (
            <Box
              key={label}
              ml={label === "Time/print" ? "auto" : undefined}
              ta={label === "Time/print" ? "right" : undefined}
            >
              <Text size="xs" c="dimmed">
                {label}
              </Text>
              <Text size="xs" fw={500}>
                {value}
              </Text>
            </Box>
          ))}
        </Group>
      </Stack>
    </Card>
  );
}

function EditPage() {
  const data = useRouteLoaderData<BomResponse>("bom");
  const layers = data?.builds ?? {};
  const depths = Object.keys(layers);

  return (
    <Stack gap="sm">
      <Title order={2} size="h4">
        Build settings
      </Title>
      {depths.length === 0 ? (
        <Text>No builds</Text>
      ) : (
        <Tabs defaultValue={"0"}>
          <Box style={{ overflowX: "auto" }}>
            <Tabs.List
              aria-label="Build depth layers"
              style={{
                flexWrap: "nowrap",
                width: "max-content",
                minWidth: "100%",
              }}
            >
              {depths.map((layer) => (
                <Tabs.Tab key={layer} value={layer} style={{ flexShrink: 0 }}>
                  Layer {layer}
                </Tabs.Tab>
              ))}
            </Tabs.List>
          </Box>
          {depths.map((layer) => (
            <Tabs.Panel key={layer} value={layer} pt="sm">
              <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
                {layers[Number(layer)].map((build) => (
                  <BuildCard
                    key={build.blueprintID}
                    build={build}
                    layer={Number(layer)}
                  />
                ))}
              </SimpleGrid>
            </Tabs.Panel>
          ))}
        </Tabs>
      )}
    </Stack>
  );
}

export default EditPage;
