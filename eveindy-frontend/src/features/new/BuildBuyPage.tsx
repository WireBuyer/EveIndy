import { useState } from "react";
import { useLoaderData, useRevalidator } from "react-router";
import {
  Alert,
  Badge,
  Box,
  Button,
  Card,
  Checkbox,
  Group,
  SimpleGrid,
  Stack,
  Tabs,
  Text,
  Title,
} from "@mantine/core";
import { ApiError, apiFetch } from "../../lib/api";
import { fetchBuyOptions, type BuyOptionsByDepth } from "./buildBuyApi";
import type { BuildBuyLoaderData } from "./buildBuyLoader";

function BuildBuyEditor({
  planId,
  initialOptions,
}: {
  planId: string;
  initialOptions: BuyOptionsByDepth;
}) {
  const [options, setOptions] = useState(initialOptions);
  const [draft, setDraft] = useState<Record<number, boolean>>({});
  const [activeLayer, setActiveLayer] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  const allOptions = Object.values(options).flat();
  const depths = Object.keys(options).sort((a, b) => Number(a) - Number(b));
  const visibleLayer = depths.some((depth) => depth === activeLayer)
    ? activeLayer
    : (depths[0] ?? null);
  const changed = allOptions.filter(
    (option) => draft[option.blueprintID] !== undefined,
  );

  function toggleChoice(blueprintID: number, savedBuy: boolean) {
    setDraft((previous) => {
      const next = { ...previous };
      if (next[blueprintID] !== undefined) delete next[blueprintID];
      else next[blueprintID] = !savedBuy;
      return next;
    });
    setSaved(false);
    setError(null);
  }

  function selectLayer(depth: string, selected: boolean) {
    if (saving) return;
    setDraft((previous) => {
      const next = { ...previous };
      for (const option of options[depth]) {
        if (selected) next[option.blueprintID] = !option.buy;
        else delete next[option.blueprintID];
      }
      return next;
    });
    setSaved(false);
    setError(null);
  }

  function discard() {
    setDraft({});
    setSaved(false);
    setError(null);
  }

  async function save() {
    if (saving || changed.length === 0) return;
    setSaving(true);
    setSaved(false);
    setError(null);
    let persisted = false;

    try {
      await apiFetch(`/api/plan/${encodeURIComponent(planId)}/buy-prints`, {
        method: "PATCH",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          buy: changed
            .filter((option) => draft[option.blueprintID])
            .map((option) => option.blueprintID),
          build: changed
            .filter((option) => !draft[option.blueprintID])
            .map((option) => option.blueprintID),
        }),
      });
      persisted = true;
      const refreshed = await fetchBuyOptions(planId);
      setOptions(refreshed);
      setDraft({});
      setSaved(true);
    } catch (error) {
      if (error instanceof ApiError && error.redirected) {
        return;
      }
      setError(
        persisted
          ? "Your choices were saved, but could not be reloaded. Save again to retry."
          : error instanceof Error
            ? error.message
            : "Could not save your choices. Please try again.",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <Stack gap="sm">
      <Title order={2} size="h4">
        Build / buy
      </Title>
      {error && (
        <Alert color="red" title="Could not finish saving" role="alert">
          {error}
        </Alert>
      )}
      {allOptions.length === 0 ? (
        <Text c="dimmed">
          No components with production recipes in this plan.
        </Text>
      ) : (
        <>
          <Group gap="xs">
            <Button
              size="xs"
              loading={saving}
              disabled={saving || changed.length === 0}
              onClick={save}
            >
              Save changes
            </Button>
            <Button
              size="xs"
              variant="default"
              disabled={saving || changed.length === 0}
              onClick={discard}
            >
              Discard changes
            </Button>
            {saved && (
              <Text size="sm" c="green" role="status">
                Choices saved.
              </Text>
            )}
          </Group>
          <Text size="xs" c="dimmed" role="status">
            {changed.length} unsaved changes
          </Text>
          <Tabs value={visibleLayer} onChange={setActiveLayer}>
            <Box style={{ overflowX: "auto" }}>
              <Tabs.List
                aria-label="Build / buy depth layers"
                style={{
                  flexWrap: "nowrap",
                  width: "max-content",
                  minWidth: "100%",
                }}
              >
                {depths.map((depth) => (
                  <Tabs.Tab key={depth} value={depth} style={{ flexShrink: 0 }}>
                    Layer {depth}
                  </Tabs.Tab>
                ))}
              </Tabs.List>
            </Box>
            {depths.map((depth) => (
              <Tabs.Panel key={depth} value={depth} pt="sm">
                <Group gap="xs" mb="sm">
                  <Button
                    size="xs"
                    variant="default"
                    disabled={saving}
                    onClick={() => selectLayer(depth, true)}
                  >
                    Select all
                  </Button>
                  <Button
                    size="xs"
                    variant="default"
                    disabled={saving}
                    onClick={() => selectLayer(depth, false)}
                  >
                    Deselect all
                  </Button>
                </Group>
                <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
                  {options[depth].map((option) => {
                    const buy = draft[option.blueprintID] ?? option.buy;
                    const pending = buy !== option.buy;
                    return (
                      <Card
                        component={Checkbox.Card}
                        key={option.blueprintID}
                        aria-label={`Change ${option.blueprintName} from ${option.buy ? "Buy to Build" : "Build to Buy"}`}
                        checked={pending}
                        disabled={saving}
                        onChange={() =>
                          toggleChoice(option.blueprintID, option.buy)
                        }
                        withBorder
                        padding="xs"
                        radius="sm"
                        style={
                          pending
                            ? {
                                borderColor:
                                  "var(--mantine-color-violet-filled)",
                              }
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
                          <Badge
                            color={buy ? "orange" : "blue"}
                            variant="light"
                          >
                            {buy ? "Buy" : "Build"}
                          </Badge>
                        </Stack>
                      </Card>
                    );
                  })}
                </SimpleGrid>
              </Tabs.Panel>
            ))}
          </Tabs>
        </>
      )}
    </Stack>
  );
}

function BuildBuyPage() {
  const data = useLoaderData<BuildBuyLoaderData>();
  const revalidator = useRevalidator();

  if (data.error) {
    return (
      <Stack gap="sm">
        <Title order={2} size="h4">
          Build / buy
        </Title>
        <Alert color="red" title="Could not load options" role="alert">
          {data.error}
        </Alert>
        <Button
          variant="light"
          onClick={() => revalidator.revalidate()}
          loading={revalidator.state === "loading"}
        >
          Retry
        </Button>
      </Stack>
    );
  }

  return (
    <BuildBuyEditor
      key={data.planId}
      planId={data.planId}
      initialOptions={data.options}
    />
  );
}

export default BuildBuyPage;
