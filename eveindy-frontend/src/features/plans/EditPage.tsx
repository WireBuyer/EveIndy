import { useState } from "react";
import { useOutletContext } from "react-router";
import {
  Badge,
  Box,
  Button,
  Card,
  Group,
  NumberInput,
  Paper,
  SimpleGrid,
  Stack,
  Tabs,
  Text,
} from "@mantine/core";
import type { BomNodeDto } from "./bom";
import {
  getSettingsError,
  type SettingsField,
  type PendingSettings,
  type RootUpdates,
  type PrintOverrides,
} from "./buildSettings";

const settingsFields = [
  { field: "me", label: "ME", width: 52, min: 0, max: 10, step: 1 },
  { field: "te", label: "TE", width: 52, min: 0, max: 20, step: 2 },
  {
    field: "runs",
    label: "Runs/print",
    width: 70,
    min: 1,
    max: undefined,
    step: 1,
  },
  {
    field: "prints",
    label: "Prints",
    width: 58,
    min: 1,
    max: undefined,
    step: 1,
  },
] as const;

function BuildCard({
  build,
  layer,
  pending,
  onChange,
}: {
  build: BomNodeDto;
  layer: number;
  pending?: PendingSettings;
  onChange: (field: SettingsField, value: number | string) => void;
}) {
  const values = { ...build, ...pending };
  const details = [
    { label: "Required", value: build.requiredQuantity },
    { label: "Produced", value: build.producedQuantity },
    { label: "Time/print", value: `${build.timePerPrint} s` },
  ];

  return (
    <Card
      withBorder
      padding="xs"
      radius="sm"
      style={
        pending
          ? { borderColor: "var(--mantine-primary-color-filled)" }
          : undefined
      }
    >
      <Stack gap="xs">
        <Box>
          <Group justify="space-between" gap="xs" wrap="nowrap">
            <Text
              size="sm"
              fw={600}
              truncate
              title={build.productName}
              style={{ flex: 1, minWidth: 0 }}
            >
              {build.productName}
            </Text>
            {pending && (
              <Badge size="xs" variant="light">
                Modified
              </Badge>
            )}
          </Group>
          <Text size="xs" c="dimmed" truncate title={build.blueprintName}>
            {build.blueprintName}
          </Text>
        </Box>
        <Group gap={6} align="flex-start">
          {settingsFields.map(({ field, label, width, min, max, step }) =>
            field === "runs" && layer !== 0 ? (
              <Box key={field} w={width}>
                <Text fz={11} c="dimmed">
                  {label}
                </Text>
                <Text
                  size="xs"
                  h={30}
                  style={{ display: "flex", alignItems: "center" }}
                >
                  {build.runs}
                </Text>
              </Box>
            ) : (
              <NumberInput
                key={field}
                label={label}
                value={values[field]}
                onChange={(value) => onChange(field, value)}
                min={min}
                max={max}
                step={step}
                allowDecimal={false}
                allowNegative={false}
                clampBehavior="none"
                error={getSettingsError(field, values[field])}
                size="xs"
                w={width}
                styles={{ label: { fontSize: 11, fontWeight: 400 } }}
              />
            ),
          )}
        </Group>
        <SimpleGrid cols={2} spacing="xs" verticalSpacing={4}>
          {details.map(({ label, value }) => (
            <Box key={label}>
              <Text size="xs" c="dimmed">
                {label}
              </Text>
              <Text size="xs" fw={500}>
                {value}
              </Text>
            </Box>
          ))}
        </SimpleGrid>
      </Stack>
    </Card>
  );
}

function EditPage() {
  const {
    roots,
    layers,
    rootUpdates,
    printOverrides,
    hasInvalidChanges,
    onBuildSettingChange,
    onApplyChanges,
    onDiscardChanges,
  } = useOutletContext<{
    roots: BomNodeDto[];
    layers: Record<number, BomNodeDto[]>;
    rootUpdates: RootUpdates;
    printOverrides: PrintOverrides;
    hasInvalidChanges: boolean;
    onBuildSettingChange: (
      layer: number,
      build: BomNodeDto,
      field: SettingsField,
      value: number | string,
    ) => void;
    onApplyChanges: () => void;
    onDiscardChanges: () => void;
  }>();
  const changedCount =
    Object.keys(rootUpdates).length + Object.keys(printOverrides).length;
  const depths = ["0", ...Object.keys(layers)].sort(
    (left, right) => Number(left) - Number(right),
  );
  const [selectedLayer, setSelectedLayer] = useState<string | null>(
    depths[0] ?? null,
  );

  if (
    roots.length === 0 &&
    Object.values(layers).every((builds) => builds.length === 0)
  ) {
    return <Text>No builds</Text>;
  }

  const activeLayer =
    selectedLayer !== null && depths.includes(selectedLayer)
      ? selectedLayer
      : depths[0];

  return (
    <Stack gap="sm">
      <Tabs value={activeLayer} onChange={setSelectedLayer} keepMounted={false}>
        <Box style={{ overflowX: "auto" }}>
          <Tabs.List
            aria-label="Build depth layers"
            style={{
              flexWrap: "nowrap",
              width: "max-content",
              minWidth: "100%",
            }}
          >
            {depths.map((layer) => {
              const pending =
                Number(layer) === 0 ? rootUpdates : printOverrides;
              const builds = layer === "0" ? roots : layers[Number(layer)];
              const count = builds.filter(
                (build) => pending[build.blueprintID],
              ).length;
              return (
                <Tabs.Tab
                  key={layer}
                  value={layer}
                  style={{ flexShrink: 0 }}
                  rightSection={
                    count > 0 ? (
                      <Badge
                        size="xs"
                        variant="light"
                        aria-label={`${count} changed builds`}
                      >
                        {count}
                      </Badge>
                    ) : undefined
                  }
                >
                  Layer {layer}
                </Tabs.Tab>
              );
            })}
          </Tabs.List>
        </Box>
        {depths.map((layer) => (
          <Tabs.Panel key={layer} value={layer} pt="sm">
            <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
              {(layer === "0" ? roots : layers[Number(layer)]).map((build) => (
                <BuildCard
                  key={build.blueprintID}
                  build={build}
                  layer={Number(layer)}
                  pending={
                    (layer === "0" ? rootUpdates : printOverrides)[
                      build.blueprintID
                    ]
                  }
                  onChange={(field, value) =>
                    onBuildSettingChange(Number(layer), build, field, value)
                  }
                />
              ))}
            </SimpleGrid>
          </Tabs.Panel>
        ))}
      </Tabs>
      {changedCount > 0 && (
        <Paper
          withBorder
          p="md"
          radius="md"
          shadow="sm"
          style={{
            position: "sticky",
            bottom: "var(--mantine-spacing-md)",
            zIndex: 1,
            backgroundColor: "var(--mantine-color-body)",
          }}
        >
          <Group justify="space-between">
            <Text size="sm" role="status">
              {changedCount} {changedCount === 1 ? "build" : "builds"} changed
            </Text>
            <Group gap="sm">
              <Button variant="default" onClick={onDiscardChanges}>
                Discard changes
              </Button>
              <Button onClick={onApplyChanges} disabled={hasInvalidChanges}>
                Apply changes
              </Button>
            </Group>
          </Group>
        </Paper>
      )}
    </Stack>
  );
}

export default EditPage;
