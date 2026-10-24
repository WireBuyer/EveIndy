import { useState, type SubmitEvent } from "react";
import { useParams } from "react-router";
import {
  Button,
  CloseButton,
  Group,
  Table,
  TextInput,
  Title,
} from "@mantine/core";
import type { BomNodeDto } from "./bom";

export type BlueprintsFormProps = {
  roots: BomNodeDto[];
  onRemoveRoot: (id: number) => void;
};

function BlueprintsForm({ roots, onRemoveRoot }: BlueprintsFormProps) {
  const [blueprintName, setBlueprintName] = useState("");
  const { planId } = useParams<{ planId: string }>();
  const name = blueprintName.trim();
  const duplicate = roots.some(
    (root) => root.blueprintName.toLowerCase() === name.toLowerCase(),
  );

  function addBlueprint(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!name || duplicate) return;
    console.log({ planId, blueprintName: name });
  }

  return (
    <section>
      <Title order={2} size="h4" mb="md">
        Blueprints
      </Title>
      <form onSubmit={addBlueprint}>
        <Group align="flex-end" gap="sm">
          <TextInput
            label="Blueprint"
            name="blueprintName"
            placeholder="Enter a blueprint"
            value={blueprintName}
            error={
              duplicate ? "This blueprint is already in the plan" : undefined
            }
            onChange={(event) => setBlueprintName(event.currentTarget.value)}
            w={350}
            maw="100%"
          />
          <Button type="submit" disabled={!name || duplicate}>
            Add
          </Button>
        </Group>
      </form>
      <Table withTableBorder mt="md">
        <Table.Thead>
          <Table.Tr>
            <Table.Th>Blueprint</Table.Th>
            <Table.Th aria-label="Remove" />
          </Table.Tr>
        </Table.Thead>
        <Table.Tbody>
          {roots.map((root) => (
            <Table.Tr key={root.blueprintID}>
              <Table.Td>{root.blueprintName}</Table.Td>
              <Table.Td>
                <CloseButton
                  aria-label={`Remove ${root.blueprintName}`}
                  onClick={() => onRemoveRoot(root.blueprintID)}
                />
              </Table.Td>
            </Table.Tr>
          ))}
        </Table.Tbody>
      </Table>
    </section>
  );
}

export default BlueprintsForm;
