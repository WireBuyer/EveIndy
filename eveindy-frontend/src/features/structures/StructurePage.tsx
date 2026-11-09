import { useState } from "react";
import { Anchor, Button, Stack, Text, Title } from "@mantine/core";
import { Link, useLoaderData, useRevalidator } from "react-router";
import StructureForm from "./StructureForm";
import type { Structure } from "./structuresApi";

function StructurePage() {
  const structure = useLoaderData<Structure>();
  const revalidator = useRevalidator();
  const [editing, setEditing] = useState(false);

  return (
    <Stack>
      <Anchor component={Link} to="/structures/" w="fit-content">
        Back to structures
      </Anchor>
      <Title order={1}>{structure.name}</Title>
      {editing ? (
        <StructureForm
          key={structure.id}
          structure={structure}
          onSaved={async () => {
            await revalidator.revalidate();
            setEditing(false);
          }}
          onCancel={() => setEditing(false)}
        />
      ) : (
        <>
          <Text>Structure type: {structure.structureName}</Text>
          <Text>
            Solar system: {structure.systemName ?? "Not set (uses Jita)"}
          </Text>
          <Text>Tax rate: {structure.taxRate * 100}%</Text>
          <Text>Rigs: {structure.rigNames.join(", ") || "None"}</Text>
          <Button
            onClick={() => setEditing(true)}
            style={{ alignSelf: "flex-start" }}
          >
            Edit structure
          </Button>
        </>
      )}
    </Stack>
  );
}

export default StructurePage;
