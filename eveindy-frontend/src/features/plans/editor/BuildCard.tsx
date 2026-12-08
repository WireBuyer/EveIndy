import {
  Box,
  Card,
  CloseButton,
  Group,
  Image,
  NumberInput,
  Stack,
  Text,
  Tooltip,
} from "@mantine/core";
import { formatDuration } from "./formatDuration";
import {
  buildSettingFields,
  type EditableBuild,
  type useBuildSettings,
} from "./useBuildSettings";

type BuildCardProps = {
  build: EditableBuild;
  layer: number;
  onChange: ReturnType<typeof useBuildSettings>["updateSettings"];
  onRemove?: () => void;
  removeDisabled?: boolean;
};

// TODO: show structure overrides for the cards. need add manufacturing/reaction filters
function BuildCard({
  build,
  layer,
  onChange,
  onRemove,
  removeDisabled,
}: BuildCardProps) {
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
        <Group gap="xs" wrap="nowrap">
          <Image
            src={`https://images.evetech.net/types/${build.blueprintID}/bp?size=64`}
            alt={build.blueprintName}
            w={64}
            h={64}
            loading="lazy"
            style={{ flexShrink: 0 }}
          />
          <Text
            size="sm"
            fw={600}
            truncate
            title={build.blueprintName}
            flex={1}
            miw={0}
          >
            {build.blueprintName}
          </Text>
          {onRemove && (
            <CloseButton
              size="sm"
              aria-label={`Remove ${build.blueprintName}`}
              onClick={onRemove}
              disabled={removeDisabled}
              style={{ alignSelf: "flex-start" }}
            />
          )}
        </Group>
        <Group gap={6} align="flex-start">
          {buildSettingFields
            .filter(
              ({ field }) =>
                build.activity === "MANUFACTURING" ||
                (field !== "me" && field !== "te"),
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
                      build.changedFields.includes(field) &&
                      !build.errors[field]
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
        <Tooltip
          label={
            <Stack gap={2}>
              <Text size="xs">
                SCC fee: {build.fees.sccFee.toLocaleString("en-US")} ISK
              </Text>
              <Text size="xs">
                System fee: {build.fees.systemFee.toLocaleString("en-US")} ISK
              </Text>
              <Text size="xs">
                Facility tax: {build.fees.facilityTax.toLocaleString("en-US")}{" "}
                ISK
              </Text>
            </Stack>
          }
          events={{ hover: true, focus: true, touch: true }}
          withArrow
        >
          <Text
            size="xs"
            tabIndex={0}
            w="fit-content"
            style={{ cursor: "help" }}
          >
            Total fee: {build.fees.total.toLocaleString("en-US")} ISK
          </Text>
        </Tooltip>
      </Stack>
    </Card>
  );
}

export default BuildCard;
