import { useState } from "react";
import { Select, SimpleGrid, Text, Title } from "@mantine/core";
import { useParams, useRevalidator, useRouteLoaderData } from "react-router";
import { ApiError, apiFetch } from "../../../lib/api";
import type { Plan } from "../planLoader";
import type { PlanEditorData } from "./planEditorLoader";

type Defaults = Plan;

// TODO: need to add filter for manufacturing/reaction structures
function DefaultStructures({
  disabled,
  onSavingChange,
}: {
  disabled: boolean;
  onSavingChange: (saving: boolean) => void;
}) {
  const plan = useRouteLoaderData<Plan>("plan")!;
  const { structures } = useRouteLoaderData<PlanEditorData>("plan-editor")!;
  const { planId } = useParams();
  const revalidator = useRevalidator();
  const [pending, setPending] = useState<Defaults | null>(null);
  const [defaults, setDefaults] = useState<Defaults>(() => ({
    defaultManufacturingStructureId: plan.defaultManufacturingStructureId,
    defaultReactionStructureId: plan.defaultReactionStructureId,
    // sent back unchanged: the defaults endpoint replaces every field
    pricingProfileId: plan.pricingProfileId,
  }));
  const values = pending ?? defaults;
  const options = structures.map(({ id, name }) => ({
    value: id,
    label: name,
  }));
  const saving = pending !== null;

  async function change(field: keyof Defaults, value: string | null) {
    if (disabled || saving || value === defaults[field]) return;
    const next = { ...defaults, [field]: value };
    setPending(next);
    onSavingChange(true);

    try {
      await apiFetch(`/api/plans/${encodeURIComponent(planId!)}/defaults`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(next),
      });
      setDefaults(next);
      await revalidator.revalidate();
    } catch (error) {
      // apiFetch logs HTTP errors and applies the existing redirect policy.
      if (!(error instanceof ApiError)) console.error(error);
    } finally {
      setPending(null);
      onSavingChange(false);
    }
  }

  return (
    <section>
      <Title order={2} size="h4" mb="md">
        Default Structures
      </Title>
      <SimpleGrid cols={2} spacing="sm">
        <Select
          label="Manufacturing"
          name="manufacturing"
          placeholder={options.length > 0 ? "Select" : "No structures yet"}
          value={values.defaultManufacturingStructureId}
          onChange={(value) =>
            void change("defaultManufacturingStructureId", value)
          }
          data={options}
          disabled={disabled || saving || options.length === 0}
          clearable
        />
        <Select
          label="Reactions"
          name="reactions"
          placeholder={options.length > 0 ? "Select" : "No structures yet"}
          value={values.defaultReactionStructureId}
          onChange={(value) => void change("defaultReactionStructureId", value)}
          data={options}
          disabled={disabled || saving || options.length === 0}
          clearable
        />
      </SimpleGrid>
      {saving && (
        <Text size="xs" c="dimmed" role="status">
          Saving structures...
        </Text>
      )}
    </section>
  );
}

export default DefaultStructures;
