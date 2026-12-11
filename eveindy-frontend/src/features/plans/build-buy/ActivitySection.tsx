import {
  Badge,
  Box,
  Button,
  Card,
  Checkbox,
  Divider,
  Group,
  SimpleGrid,
  Stack,
  Text,
} from "@mantine/core";
import type { BuyOption } from "./buildBuyApi";

// One activity's prints in a layer: a divider, select buttons, and the cards.
function ActivitySection({
  label,
  options,
  draft,
  saving,
  onToggle,
  onSelectAll,
}: {
  label: string;
  options: BuyOption[];
  draft: Record<number, boolean>;
  saving: boolean;
  onToggle: (blueprintID: number, savedBuy: boolean) => void;
  onSelectAll: (options: BuyOption[], selected: boolean) => void;
}) {
  if (options.length === 0) return null;

  return (
    <Box mb="md">
      <Divider label={label} labelPosition="left" mb="xs" />
      <Group gap="xs" mb="sm">
        <Button
          size="xs"
          variant="default"
          disabled={saving}
          onClick={() => onSelectAll(options, true)}
        >
          Select all
        </Button>
        <Button
          size="xs"
          variant="default"
          disabled={saving}
          onClick={() => onSelectAll(options, false)}
        >
          Deselect all
        </Button>
      </Group>
      <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
        {options.map((option) => {
          const buy = draft[option.blueprintID] ?? option.buy;
          const pending = buy !== option.buy;
          return (
            <Card
              component={Checkbox.Card}
              key={option.blueprintID}
              aria-label={`Change ${option.blueprintName} from ${option.buy ? "Buy to Build" : "Build to Buy"}`}
              checked={pending}
              disabled={saving}
              onChange={() => onToggle(option.blueprintID, option.buy)}
              withBorder
              padding="xs"
              radius="sm"
              style={
                pending
                  ? { borderColor: "var(--mantine-color-violet-filled)" }
                  : undefined
              }
            >
              <Stack gap="xs">
                <Group align="flex-start" wrap="nowrap">
                  <Checkbox.Indicator
                    color="violet"
                    disabled={saving}
                    aria-hidden
                  />
                  <Box miw={0} flex={1}>
                    <Text
                      size="sm"
                      fw={600}
                      truncate
                      title={option.blueprintName}
                    >
                      {option.blueprintName}
                    </Text>
                  </Box>
                </Group>
                <Badge color={buy ? "orange" : "blue"} variant="light">
                  {buy ? "Buy" : "Build"}
                </Badge>
              </Stack>
            </Card>
          );
        })}
      </SimpleGrid>
    </Box>
  );
}

export default ActivitySection;
