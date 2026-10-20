import type { Dispatch, SetStateAction, SubmitEvent } from "react";
import {
  Button,
  CloseButton,
  Group,
  NumberInput,
  Table,
  TextInput,
  Title,
} from "@mantine/core";

type BlueprintEntry = {
  blueprintName: string;
  me: number;
  te: number;
  runs: number;
  prints: number;
};

export type Blueprints = Record<string, BlueprintEntry>;

function BlueprintsForm({ blueprints, setBlueprints }: {
  blueprints: Blueprints;
  setBlueprints: Dispatch<SetStateAction<Blueprints>>;
}) {
  function addBlueprint(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const blueprintEntry: BlueprintEntry = {
      blueprintName: String(data.get("blueprintName") ?? "").trim(),
      me: Number(data.get("me")),
      te: Number(data.get("te")),
      runs: Number(data.get("runs")),
      prints: Number(data.get("prints")),
    };

    setBlueprints((current) => ({
      ...current,
      [blueprintEntry.blueprintName]: blueprintEntry,
    }));
  }

  function removeBlueprint(blueprintName: string) {
    setBlueprints((current) => {
      const next = { ...current };
      delete next[blueprintName];
      return next;
    });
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
            w={350}
            maw="100%"
          />
          <NumberInput label="ME" name="me" defaultValue={0} w={80} />
          <NumberInput label="TE" name="te" defaultValue={0} w={80} />
          <NumberInput label="Runs" name="runs" defaultValue={1} w={80} />
          <NumberInput label="Prints" name="prints" defaultValue={1} w={80} />
          <Button type="submit">Add</Button>
        </Group>
      </form>
      <Table withTableBorder mt="md">
        <Table.Thead>
          <Table.Tr>
            <Table.Th>Blueprint</Table.Th>
            <Table.Th>ME</Table.Th>
            <Table.Th>TE</Table.Th>
            <Table.Th>Runs</Table.Th>
            <Table.Th>Prints</Table.Th>
            <Table.Th aria-label="Remove" />
          </Table.Tr>
        </Table.Thead>
        <Table.Tbody>
          {Object.values(blueprints).map((blueprintEntry) => (
            <Table.Tr key={blueprintEntry.blueprintName}>
              <Table.Td>{blueprintEntry.blueprintName}</Table.Td>
              <Table.Td>{blueprintEntry.me}</Table.Td>
              <Table.Td>{blueprintEntry.te}</Table.Td>
              <Table.Td>{blueprintEntry.runs}</Table.Td>
              <Table.Td>{blueprintEntry.prints}</Table.Td>
              <Table.Td>
                <CloseButton
                  aria-label={`Remove ${blueprintEntry.blueprintName}`}
                  onClick={() => removeBlueprint(blueprintEntry.blueprintName)}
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
