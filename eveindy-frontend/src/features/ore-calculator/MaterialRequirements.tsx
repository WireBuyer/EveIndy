import { Group, NumberInput, Stack, Text } from "@mantine/core";

import type { MaterialRequirement } from "./mineralRequirements";

type Props = {
  requirements: MaterialRequirement[];
  readOnly?: boolean;
  onChange?: (requirements: MaterialRequirement[]) => void;
};

export default function MaterialRequirements({
  requirements,
  readOnly = false,
  onChange,
}: Props) {
  return (
    <Stack gap="xs">
      {requirements.map((material) => (
        <Group
          key={material.materialTypeID}
          justify="space-between"
          wrap="nowrap"
        >
          <Text size="sm">{material.materialName}</Text>
          <NumberInput
            aria-label={`${material.materialName} required quantity`}
            value={material.quantity}
            readOnly={readOnly}
            hideControls={readOnly}
            min={0}
            allowNegative={false}
            allowDecimal={false}
            thousandSeparator=","
            w={180}
            maw="55%"
            onChange={(value) =>
              onChange?.(
                requirements.map((row) =>
                  row.materialTypeID === material.materialTypeID
                    ? {
                        ...row,
                        quantity: typeof value === "number" ? value : 0,
                      }
                    : row,
                ),
              )
            }
          />
        </Group>
      ))}
      {requirements.length === 0 && (
        <Text size="sm" c="dimmed">
          No minerals required.
        </Text>
      )}
    </Stack>
  );
}
