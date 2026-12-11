import { useState } from "react";
import { useLoaderData } from "react-router";
import {
  Alert,
  Box,
  Button,
  Group,
  Stack,
  Switch,
  Tabs,
  Text,
  Title,
} from "@mantine/core";
import { ApiError, apiFetch } from "../../../lib/api";
import ActivitySection from "./ActivitySection";
import {
  fetchBuyOptions,
  type BuyOption,
  type BuyOptionsByDepth,
} from "./buildBuyApi";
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
  // matches the loader, which loads the pruned view
  const [pruned, setPruned] = useState(true);
  const [loadingView, setLoadingView] = useState(false);

  const allOptions = Object.values(options).flat();
  const depths = Object.keys(options);
  const visibleLayer = depths.some((depth) => depth === activeLayer)
    ? activeLayer
    : (depths[0] ?? null);
  // read from the draft, not the visible options, so changes to prints hidden by the view are kept
  const changed = Object.keys(draft).map(Number);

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

  function selectGroup(group: BuyOption[], selected: boolean) {
    if (saving) return;
    setDraft((previous) => {
      const next = { ...previous };
      for (const option of group) {
        if (selected) next[option.blueprintID] = !option.buy;
        else delete next[option.blueprintID];
      }
      return next;
    });
    setSaved(false);
    setError(null);
  }

  async function changeView(nextPruned: boolean) {
    if (saving || loadingView) return;
    setLoadingView(true);
    setError(null);
    try {
      setOptions(await fetchBuyOptions(planId, nextPruned));
      setPruned(nextPruned);
    } catch (error) {
      if (error instanceof ApiError && error.redirected) {
        return;
      }
      setError(
        error instanceof Error
          ? error.message
          : "Could not change the view. Please try again.",
      );
    } finally {
      setLoadingView(false);
    }
  }

  function discard() {
    setDraft({});
    setSaved(false);
    setError(null);
  }

  async function save() {
    if (saving || loadingView || changed.length === 0) return;
    setSaving(true);
    setSaved(false);
    setError(null);
    let persisted = false;

    try {
      await apiFetch(`/api/plans/${encodeURIComponent(planId)}/buy-prints`, {
        method: "PATCH",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          buy: changed.filter((blueprintID) => draft[blueprintID]),
          build: changed.filter((blueprintID) => !draft[blueprintID]),
        }),
      });
      persisted = true;
      const refreshed = await fetchBuyOptions(planId, pruned);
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
        <Alert color="red" title="Something went wrong" role="alert">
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
            <Switch
              ml="auto"
              label="Show all prints"
              checked={!pruned}
              disabled={saving || loadingView}
              onChange={(event) => changeView(!event.currentTarget.checked)}
            />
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
            {depths.map((depth) => {
              const layer = options[depth];
              const manufacturing = layer.filter(
                (option) => option.activity === "MANUFACTURING",
              );
              const reactions = layer.filter(
                (option) => option.activity === "REACTION",
              );

              return (
                <Tabs.Panel key={depth} value={depth} pt="sm">
                  <ActivitySection
                    label="Manufacturing"
                    options={manufacturing}
                    draft={draft}
                    saving={saving}
                    onToggle={toggleChoice}
                    onSelectAll={selectGroup}
                  />
                  <ActivitySection
                    label="Reaction"
                    options={reactions}
                    draft={draft}
                    saving={saving}
                    onToggle={toggleChoice}
                    onSelectAll={selectGroup}
                  />
                </Tabs.Panel>
              );
            })}
          </Tabs>
        </>
      )}
    </Stack>
  );
}

function BuildBuyPage() {
  const data = useLoaderData<BuildBuyLoaderData>();

  if (data.error) {
    return (
      <Stack gap="sm">
        <Title order={2} size="h4">
          Build / buy
        </Title>
        <Alert color="red" title="Could not load options" role="alert">
          {data.error}
        </Alert>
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
