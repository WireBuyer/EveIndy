import { useState, type SubmitEvent } from "react";
import { Button, Group, TextInput } from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import type { BomResponse } from "../bom";

type AddBlueprintFormProps = {
  disabled: boolean;
  onAdd: (name: string) => Promise<boolean>;
};

function AddBlueprintForm({ disabled, onAdd }: AddBlueprintFormProps) {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const [blueprintName, setBlueprintName] = useState("");
  const [duplicateError, setDuplicateError] = useState(false);
  const name = blueprintName.trim();

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (disabled || !name) return;
    const duplicate = (bom.builds[0] ?? []).some(
      (root) => root.blueprintName.toLowerCase() === name.toLowerCase(),
    );
    setDuplicateError(duplicate);
    if (!duplicate && (await onAdd(name))) setBlueprintName("");
  }

  return (
    <form onSubmit={submit}>
      <TextInput
        label="Blueprint"
        name="blueprintName"
        placeholder="Enter a blueprint"
        value={blueprintName}
        disabled={disabled}
        onChange={(event) => {
          setBlueprintName(event.currentTarget.value);
          setDuplicateError(false);
        }}
        error={
          duplicateError ? "This blueprint is already in the plan" : undefined
        }
        w={430}
        maw="100%"
        inputContainer={(input) => (
          <Group gap="sm" wrap="nowrap">
            {input}
            <Button type="submit" disabled={disabled || !name}>
              Add
            </Button>
          </Group>
        )}
      />
    </form>
  );
}

export default AddBlueprintForm;
