import { useState } from "react";
import {
  Alert,
  Box,
  Button,
  Divider,
  Fieldset,
  Group,
  SimpleGrid,
  Stack,
  Tabs,
  Text,
  Title,
} from "@mantine/core";
import { useParams, useRevalidator, useRouteLoaderData } from "react-router";
import { ApiError, apiFetch } from "../../../lib/api";
import {
  estimateProfit,
  exportVolume,
  materialCost,
  saleValue,
  type BomResponse,
} from "../bom";
import AddBlueprintForm from "./AddBlueprintForm";
import BuildCard from "./BuildCard";
import DefaultStructures from "./DefaultStructures";
import { useBuildSettings } from "./useBuildSettings";

// Whole ISK, or "unknown" when some item has no price.
function formatIsk(value: number | null) {
  return value === null
    ? "unknown"
    : `${Math.round(value).toLocaleString("en-US")} ISK`;
}

function PlanEditor({ planId, bom }: { planId: string; bom: BomResponse }) {
  const { layers, updateSettings, pendingCount, status, save, discard } =
    useBuildSettings(planId, bom);
  const revalidator = useRevalidator();
  const [changingRoots, setChangingRoots] = useState(false);
  const [savingDefaults, setSavingDefaults] = useState(false);
  const [selectedLayer, setSelectedLayer] = useState<string | null>("0");
  const depths = Object.keys(layers);
  const busy =
    status.saving ||
    changingRoots ||
    savingDefaults ||
    revalidator.state !== "idle";
  const rootsLocked = busy || pendingCount > 0;
  const sale = saleValue(bom);
  const materials = materialCost(bom);
  const profit = estimateProfit(bom);

  const rootsUrl = `/api/plans/${encodeURIComponent(planId)}/root-prints`;

  async function addRoot(blueprintID: number): Promise<boolean> {
    const added = await changeRoots(rootsUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ blueprintID }),
    });
    if (added) setSelectedLayer("0");
    return added;
  }

  function removeRoot(blueprintID: number) {
    return changeRoots(`${rootsUrl}/${blueprintID}`, { method: "DELETE" });
  }

  // Sends one root change, then reloads the calculation.
  // TODO: move the root add/delete requests into plansApi.ts like the other api calls
  async function changeRoots(url: string, init: RequestInit): Promise<boolean> {
    if (rootsLocked) return false;
    setChangingRoots(true);
    try {
      await apiFetch(url, init);
      await revalidator.revalidate();
      return true;
    } catch (error) {
      // apiFetch logs HTTP errors and applies the existing redirect policy.
      if (!(error instanceof ApiError)) console.error(error);
      return false;
    } finally {
      setChangingRoots(false);
    }
  }

  return (
    <Stack gap="sm">
      <Title order={1}>Plan</Title>
      <AddBlueprintForm disabled={rootsLocked} onAdd={addRoot} />
      <DefaultStructures disabled={busy} onSavingChange={setSavingDefaults} />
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
              disabled={!status.canSave || busy}
              onClick={save}
            >
              Save changes
            </Button>
            <Button
              size="xs"
              variant="default"
              disabled={busy || pendingCount === 0}
              onClick={discard}
            >
              Discard changes
            </Button>
          </Group>
          <Stack gap={2} role="status">
            <Text size="xs" c="dimmed">
              {status.saving
                ? "Saving changes..."
                : changingRoots
                  ? "Updating blueprints..."
                  : pendingCount > 0
                    ? `${pendingCount} unsaved ${pendingCount === 1 ? "config" : "configs"}.`
                    : "All changes saved."}
            </Text>
            <Text
              size="xs"
              c="dimmed"
              style={{ visibility: pendingCount > 0 ? "visible" : "hidden" }}
            >
              Save or discard your changes before adding or removing blueprints.
            </Text>
          </Stack>
          {status.hasErrors && (
            <Text size="xs" c="red" role="alert">
              Correct the highlighted settings before saving.
            </Text>
          )}
          <Group gap="xl">
            <Text size="sm" fw={600}>
              Est. profit:{" "}
              {profit === null
                ? "unknown (some items have no price)"
                : `${Math.round(profit).toLocaleString("en-US")} ISK`}
            </Text>
            <Text size="sm" fw={600}>
              Total export:{" "}
              {exportVolume(bom).toLocaleString("en-US", {
                maximumFractionDigits: 2,
              })}{" "}
              m3
            </Text>
          </Group>
          <Group gap="xl">
            <Text size="sm" fw={600}>
              Total sell: {formatIsk(sale)}
            </Text>
            <Divider orientation="vertical" />
            <Text size="sm" fw={600}>
              Total costs:{" "}
              {formatIsk(materials === null ? null : materials + bom.totalFee)}
            </Text>
            <Text size="sm" fw={600}>
              Total material cost: {formatIsk(materials)}
            </Text>
            <Text size="sm" fw={600}>
              Total job fees: {bom.totalFee.toLocaleString("en-US")} ISK
            </Text>
          </Group>
          <Tabs
            value={
              depths.includes(selectedLayer ?? "") ? selectedLayer : depths[0]
            }
            onChange={setSelectedLayer}
          >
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
                <Fieldset
                  variant="unstyled"
                  disabled={busy}
                  aria-label={`Layer ${layer} build settings`}
                >
                  <SimpleGrid cols={{ base: 1, sm: 2, lg: 3 }} spacing="sm">
                    {layers[Number(layer)].map((build) => (
                      <BuildCard
                        key={build.blueprintID}
                        build={build}
                        layer={Number(layer)}
                        onChange={updateSettings}
                        {...(layer === "0"
                          ? {
                              onRemove: () => {
                                void removeRoot(build.blueprintID);
                              },
                              removeDisabled: rootsLocked,
                            }
                          : {})}
                      />
                    ))}
                  </SimpleGrid>
                </Fieldset>
              </Tabs.Panel>
            ))}
          </Tabs>
        </>
      )}
    </Stack>
  );
}

function PlanPage() {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const { planId } = useParams();
  return <PlanEditor key={planId} planId={planId!} bom={bom} />;
}

export default PlanPage;
