import { useState } from "react";
import {
  Box,
  Button,
  Divider,
  Group,
  NumberInput,
  Paper,
  Stack,
  Switch,
  Text,
  Title,
} from "@mantine/core";
import type { MaterialRequirement } from "./mineralRequirements";
import { previewOres } from "./orePreview";

type Props = {
  requirements: MaterialRequirement[];
  // the page supplies this: a picker when standalone, the plan's settings in a plan
  structure: string | null;
};

export default function OreCalculator({ requirements }: Props) {
  // ore id -> most units to buy. no entry means no limit, 0 excludes the ore
  const [maxBuy, setMaxBuy] = useState<Record<string, number>>({});
  const [allowMinerals, setAllowMinerals] = useState(true);

  return (
    <Paper withBorder p="md" radius="sm">
      <Stack gap="md">
        <Box>
          <Title order={2} size="h4">
            Ore options
          </Title>
          <Text size="xs" c="dimmed">
            Edit purchase limits. Set max buy to 0 to exclude an ore.
          </Text>
        </Box>
        <Stack gap="xs">
          {previewOres.map((ore) => (
            <Group key={ore.id} justify="space-between" wrap="nowrap">
              <Text size="sm">{ore.name}</Text>
              <NumberInput
                w={190}
                value={maxBuy[ore.id] ?? ""}
                min={0}
                allowNegative={false}
                allowDecimal={false}
                thousandSeparator=","
                onChange={(value) => {
                  const next = { ...maxBuy };
                  if (typeof value === "number") {
                    next[ore.id] = value;
                  } else {
                    delete next[ore.id];
                  }
                  setMaxBuy(next);
                }}
              />
            </Group>
          ))}
        </Stack>
        <Divider />
        <Group justify="space-between" align="flex-end">
          <Stack gap={4}>
            <Switch
              label="Allow direct mineral purchases"
              checked={allowMinerals}
              onChange={(event) =>
                setAllowMinerals(event.currentTarget.checked)
              }
            />
            <Text size="xs" c="dimmed">
              Buy minerals when cheaper or when ore limits leave a shortfall.
            </Text>
          </Stack>
          <Button
            onClick={() => console.log("calculating...")}
            disabled={requirements.every((material) => material.quantity === 0)}
          >
            Convert minerals
          </Button>
        </Group>
      </Stack>
    </Paper>
  );
}
