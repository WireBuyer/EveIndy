import { useState, type SubmitEvent } from "react";
import {
  Button,
  Fieldset,
  Group,
  Stack,
  Textarea,
  TextInput,
  Title,
} from "@mantine/core";
import { ApiError } from "../../lib/api";
import { createPlan, type PlanSummary } from "./plansApi";

type PlanFormProps = {
  onSaved: (plan: PlanSummary) => void | Promise<void>;
  onCancel: () => void;
};

function PlanForm({ onSaved, onCancel }: PlanFormProps) {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [saving, setSaving] = useState(false);
  const canSave = name.trim().length > 0;

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (saving || !canSave) return;

    setSaving(true);
    try {
      const plan = await createPlan(name.trim(), description.trim());
      await onSaved(plan);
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
            Create plan
          </Title>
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
          <Textarea
            label="Description"
            name="description"
            placeholder="Optional"
            maxLength={100}
            value={description}
            onChange={(event) => setDescription(event.currentTarget.value)}
          />
          <Group>
            <Button type="submit" loading={saving} disabled={!canSave}>
              Create plan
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

export default PlanForm;
