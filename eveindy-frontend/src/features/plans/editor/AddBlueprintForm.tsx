import { useMemo, useState, type SubmitEvent } from "react";
import { Button, Group } from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import BlueprintSelect from "../../../components/BlueprintSelect";
import type { BomResponse } from "../bom";
import type { PlanEditorData } from "./planEditorLoader";

type AddBlueprintFormProps = {
  disabled: boolean;
  onAdd: (blueprintID: number) => Promise<boolean>;
};

function AddBlueprintForm({ disabled, onAdd }: AddBlueprintFormProps) {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const { blueprints } = useRouteLoaderData<PlanEditorData>("plan-editor")!;
  const [blueprintID, setBlueprintID] = useState<number | null>(null);

  // Blueprints already in the plan are left out, so they can't be added twice.
  const available = useMemo(() => {
    const roots = new Set(
      (bom.builds[0] ?? []).map((root) => root.blueprintID),
    );
    return blueprints.filter((blueprint) => !roots.has(blueprint.blueprintID));
  }, [blueprints, bom]);

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (disabled || blueprintID === null) return;
    if (await onAdd(blueprintID)) setBlueprintID(null);
  }

  return (
    <form onSubmit={submit}>
      {/* flex-end lines the button up with the input, not its label */}
      <Group align="flex-end" gap="sm" wrap="nowrap">
        <BlueprintSelect
          blueprints={available}
          value={blueprintID}
          onChange={setBlueprintID}
          disabled={disabled}
        />
        <Button type="submit" disabled={disabled || blueprintID === null}>
          Add
        </Button>
      </Group>
    </form>
  );
}

export default AddBlueprintForm;
