import { useState, type SubmitEvent } from "react";
import {
  Button,
  Fieldset,
  Group,
  NumberInput,
  Select,
  Stack,
  TextInput,
  Title,
} from "@mantine/core";
import { ApiError } from "../../lib/api";
import { saveStructure, type Structure } from "./structuresApi";

type StructureFormProps = {
  structure?: Structure;
  onSaved: (structure: Structure) => void | Promise<void>;
  onCancel: () => void;
};

function StructureForm({ structure, onSaved, onCancel }: StructureFormProps) {
  const [name, setName] = useState(structure?.name ?? "");
  const [structureName, setStructureName] = useState<string | null>(
    structure?.structureName ?? null,
  );
  const [systemName, setSystemName] = useState(structure?.systemName ?? "");
  const [taxPercent, setTaxPercent] = useState<number | string>(
    structure ? structure.taxRate * 100 : 0,
  );
  const [rigNames, setRigNames] = useState(() =>
    Array.from({ length: 3 }, (_, index) => structure?.rigNames[index] ?? ""),
  );
  const [saving, setSaving] = useState(false);
  const validTax =
    typeof taxPercent === "number" && taxPercent >= 0 && taxPercent <= 100;
  const canSave = name.trim().length > 0 && structureName !== null && validTax;

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (saving || !canSave || !structureName || typeof taxPercent !== "number")
      return;

    setSaving(true);
    try {
      const saved = await saveStructure(
        {
          name: name.trim(),
          structureName,
          systemName: systemName.trim() || null,
          taxRate: taxPercent / 100,
          rigNames: rigNames.map((rig) => rig.trim()).filter(Boolean),
        },
        structure?.id,
      );
      await onSaved(saved);
    } catch (error) {
      // apiFetch already logs HTTP errors and applies the existing redirect policy.
      if (!(error instanceof ApiError)) console.error(error);
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={submit}>
      <Fieldset variant="unstyled" disabled={saving} maw={480} miw={0}>
        <Stack gap="sm">
          <Title order={2} size="h4">
            {structure ? "Edit structure" : "Create structure"}
          </Title>
          <Group align="flex-start" gap="sm">
            <TextInput
              label="Name"
              name="name"
              required
              maxLength={75}
              value={name}
              onChange={(event) => setName(event.currentTarget.value)}
              w={260}
              maw="100%"
            />
            <Select
              label="Type"
              name="structureName"
              placeholder="Select"
              data={[
                "Station",
                "Raitaru",
                "Azbel",
                "Sotiyo",
                {
                  group: "Reactions",
                  items: ["Athanor", "Tatara"],
                },
              ]}
              value={structureName}
              onChange={setStructureName}
              allowDeselect={false}
              required
              w={180}
              maw="100%"
            />
          </Group>
          <Group align="flex-start" gap="sm">
            <TextInput
              label="System"
              name="systemName"
              placeholder="Optional. Defaults to Jita."
              value={systemName}
              onChange={(event) => setSystemName(event.currentTarget.value)}
              w={260}
              maw="100%"
            />
            <NumberInput
              label="Tax (%)"
              name="taxRate"
              value={taxPercent}
              onChange={setTaxPercent}
              min={0}
              max={100}
              allowNegative={false}
              required
              w={110}
            />
          </Group>
          {rigNames.map((rig, index) => (
            <TextInput
              key={index}
              label={`Rig ${index + 1}`}
              name={`rig${index + 1}`}
              placeholder="Optional rig name"
              value={rig}
              onChange={(event) => {
                const value = event.currentTarget.value;
                setRigNames((current) =>
                  current.map((name, position) =>
                    position === index ? value : name,
                  ),
                );
              }}
            />
          ))}
          <Group>
            <Button type="submit" loading={saving} disabled={!canSave}>
              {structure ? "Save changes" : "Create structure"}
            </Button>
            <Button type="button" variant="default" onClick={onCancel}>
              Cancel
            </Button>
          </Group>
        </Stack>
      </Fieldset>
    </form>
  );
}

export default StructureForm;
