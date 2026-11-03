import { useParams, useRouteLoaderData } from "react-router";
import {
  Alert,
  Box,
  Button,
  Card,
  Group,
  NumberInput,
  SimpleGrid,
  Stack,
  Tabs,
  Text,
  Title,
} from "@mantine/core";
import type { BomResponse } from "../../plans/bom";
import { formatDuration } from "../formatDuration";
import {
  buildSettingFields,
  useBuildSettings,
  type EditableBuild,
} from "./useBuildSettings";

function BuildCard({
  build,
  layer,
  onChange,
}: {
  build: EditableBuild;
  layer: number;
  onChange: ReturnType<typeof useBuildSettings>["updateSettings"];
}) {
  const details = [
    { label: "Required", value: build.requiredQuantity },
    { label: "Produced", value: build.producedQuantity },
    { label: "Time/print", value: formatDuration(build.timePerPrint) },
  ];

  return (
    <Card
      withBorder
      padding="xs"
      radius="sm"
      style={
        build.changedFields.length > 0
          ? { borderColor: "var(--mantine-color-violet-filled)" }
          : undefined
      }
    >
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
          {buildSettingFields
            .filter(
              ({ field }) =>
                build.activityID === 1 || (field !== "me" && field !== "te"),
            )
            .map(({ field, label, min, max, step }) => (
              <NumberInput
                key={field}
                label={label}
                value={build[field]}
                onChange={(value) =>
                  onChange({
                    blueprintID: build.blueprintID,
                    me: build.me,
                    te: build.te,
                    prints: build.prints,
                    ...(layer === 0 ? { runs: build.runs } : {}),
                    [field]: value === "" ? min : Number(value),
                  })
                }
                error={build.errors[field]}
                min={min}
                max={max}
                step={step}
                clampBehavior="blur"
                readOnly={field === "runs" && layer !== 0}
                hideControls={field === "runs" && layer !== 0}
                allowDecimal={false}
                allowNegative={false}
                size="xs"
                w={64}
                styles={{
                  label: { fontSize: 11, fontWeight: 400 },
                  input: {
                    borderColor:
                      build.changedFields.includes(field) && !build.errors[field]
                        ? "var(--mantine-color-violet-filled)"
                        : undefined,
                  },
                }}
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

function BuildSettingsEditor({
  planId,
  bom,
}: {
  planId: string;
  bom: BomResponse;
}) {
  const { layers, updateSettings, pendingCount, status, save, discard } =
    useBuildSettings(planId, bom);
  const depths = Object.keys(layers).sort((a, b) => Number(a) - Number(b));
  const disabled = status.saving;

  return (
    <Stack gap="sm">
      <Title order={2} size="h4">
        Build settings
      </Title>
      {status.error && (
        <Alert color="red" title="Could not save settings" role="alert">
          {status.error}
        </Alert>
      )}
      {depths.length === 0 ? (
        <Text>No builds</Text>
      ) : (
        <>
          <Group gap="xs">
            <Button
              size="xs"
              loading={status.saving}
              disabled={!status.canSave}
              onClick={save}
            >
              Save changes
            </Button>
            <Button
              size="xs"
              variant="default"
              disabled={disabled || pendingCount === 0}
              onClick={discard}
            >
              Discard changes
            </Button>
            {status.saved && (
              <Text size="sm" c="green" role="status">
                Settings saved.
              </Text>
            )}
          </Group>
          <Text size="xs" c="dimmed" role="status">
            {pendingCount} unsaved {pendingCount === 1 ? "config" : "configs"}
          </Text>
          {status.hasErrors && (
            <Text size="xs" c="red" role="alert">
              Correct the highlighted settings before saving.
            </Text>
          )}
          {depths.length > 0 && (
            <Tabs defaultValue={depths[0]}>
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
                    <Tabs.Tab
                      key={layer}
                      value={layer}
                      style={{ flexShrink: 0 }}
                    >
                      Layer {layer}
                    </Tabs.Tab>
                  ))}
                </Tabs.List>
              </Box>
              {depths.map((layer) => (
                <Tabs.Panel key={layer} value={layer} pt="sm">
                  <Box
                    component="fieldset"
                    disabled={disabled}
                    aria-label={`Layer ${layer} build settings`}
                    m={0}
                    p={0}
                    miw={0}
                    style={{ border: 0 }}
                  >
                    <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
                      {layers[Number(layer)].map((build) => (
                        <BuildCard
                          key={build.blueprintID}
                          build={build}
                          layer={Number(layer)}
                          onChange={updateSettings}
                        />
                      ))}
                    </SimpleGrid>
                  </Box>
                </Tabs.Panel>
              ))}
            </Tabs>
          )}
        </>
      )}
    </Stack>
  );
}

function EditPage() {
  const data = useRouteLoaderData<BomResponse>("bom");
  const { planId } = useParams();

  return <BuildSettingsEditor key={planId} planId={planId!} bom={data!} />;
}

export default EditPage;
