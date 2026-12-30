import { useEffect, useState } from "react";
import { Select, Stack, Title } from "@mantine/core";
import { useLoaderData } from "react-router";
import BlueprintSelect from "../blueprints/BlueprintSelect";
import { useAuth } from "../auth/auth";
import {
  getStructures,
  type StructureSummary,
} from "../structures/structuresApi";
import type { ResearchData } from "./researchLoader";

// value of the temporary structure option; saved structures use their UUIDs, so they can't clash
const CUSTOM_STRUCTURE = "custom";

type StructurePickerProps = {
  signedIn: boolean;
  value: string;
  onChange: (value: string) => void;
};

// custom is always available; saved structures are added for signed in users
function StructurePicker({ signedIn, value, onChange }: StructurePickerProps) {
  const [structures, setStructures] = useState<StructureSummary[]>([]);

  useEffect(() => {
    if (!signedIn) return;
    // on failure the list just keeps the custom option
    getStructures().then(setStructures).catch(console.error);
  }, [signedIn]);

  const data = [
    { value: CUSTOM_STRUCTURE, label: "Custom (temporary)" },
    ...(structures.length > 0
      ? [
          {
            group: "Your structures",
            items: structures.map(({ id, name }) => ({
              value: id,
              label: name,
            })),
          },
        ]
      : []),
  ];

  return (
    <Select<string>
      label="Structure"
      data={data}
      value={value}
      onChange={(selected) => {
        if (selected !== null) onChange(selected);
      }}
      allowDeselect={false}
      w={430}
      maw="100%"
    />
  );
}

function ResearchPage() {
  const { blueprints } = useLoaderData<ResearchData>();
  const { user } = useAuth();
  const [blueprintID, setBlueprintID] = useState<number | null>(null);
  const [structureId, setStructureId] = useState(CUSTOM_STRUCTURE);

  return (
    <Stack gap="sm">
      <Title order={1}>Research</Title>
      <BlueprintSelect
        blueprints={blueprints}
        value={blueprintID}
        onChange={setBlueprintID}
      />
      {/* the key resets the picker on login and logout, so old structures don't stay listed */}
      <StructurePicker
        key={user ? "signed-in" : "signed-out"}
        signedIn={user !== null}
        value={user ? structureId : CUSTOM_STRUCTURE}
        onChange={setStructureId}
      />
    </Stack>
  );
}

export default ResearchPage;
