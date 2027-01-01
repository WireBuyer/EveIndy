import { useEffect, useState, type SubmitEvent } from "react";
import { Button, Group, Select, Stack, Title } from "@mantine/core";
import { useLoaderData } from "react-router";
import BlueprintSelect from "../blueprints/BlueprintSelect";
import { useAuth } from "../auth/auth";
import {
  getStructures,
  type StructureSummary,
} from "../structures/structuresApi";
import { calculateResearch, type ResearchLevels } from "./researchApi";
import type { ResearchData } from "./researchLoader";

// value of the temporary structure option; saved structures use their UUIDs, so they can't clash
const CUSTOM_STRUCTURE = "custom";

const ME_LEVELS = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
const TE_LEVELS = [0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20];

type LevelSelectProps = {
  label: string;
  levels: number[];
  value: number;
  onChange: (value: number) => void;
};

function LevelSelect({ label, levels, value, onChange }: LevelSelectProps) {
  return (
    <Select<number>
      label={label}
      data={levels.map((level) => ({ value: level, label: String(level) }))}
      value={value}
      onChange={(selected) => {
        if (selected !== null) onChange(selected);
      }}
      allowDeselect={false}
      w={100}
    />
  );
}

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
    { value: CUSTOM_STRUCTURE, label: "Custom" },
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
  const [levels, setLevels] = useState<ResearchLevels>({
    meCurrent: 0,
    meTarget: 10,
    teCurrent: 0,
    teTarget: 20,
  });
  const [result, setResult] = useState<unknown>(null);

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    if (blueprintID === null) return;
    setResult(await calculateResearch({ blueprintID, ...levels }));
  }

  return (
    <Stack gap="sm">
      <Title order={1}>Research</Title>
      <form onSubmit={submit}>
        <Stack gap="sm">
          <BlueprintSelect
            blueprints={blueprints}
            value={blueprintID}
            onChange={setBlueprintID}
          />
          {/* each list leaves out levels that would put current above target */}
          <Group>
            <LevelSelect
              label="Current ME"
              levels={ME_LEVELS.filter((level) => level <= levels.meTarget)}
              value={levels.meCurrent}
              onChange={(meCurrent) => setLevels({ ...levels, meCurrent })}
            />
            <LevelSelect
              label="Target ME"
              levels={ME_LEVELS.filter((level) => level >= levels.meCurrent)}
              value={levels.meTarget}
              onChange={(meTarget) => setLevels({ ...levels, meTarget })}
            />
          </Group>
          <Group>
            <LevelSelect
              label="Current TE"
              levels={TE_LEVELS.filter((level) => level <= levels.teTarget)}
              value={levels.teCurrent}
              onChange={(teCurrent) => setLevels({ ...levels, teCurrent })}
            />
            <LevelSelect
              label="Target TE"
              levels={TE_LEVELS.filter((level) => level >= levels.teCurrent)}
              value={levels.teTarget}
              onChange={(teTarget) => setLevels({ ...levels, teTarget })}
            />
          </Group>
          {/* the key resets the picker on login and logout, so old structures don't stay listed */}
          <StructurePicker
            key={user ? "signed-in" : "signed-out"}
            signedIn={user !== null}
            value={user ? structureId : CUSTOM_STRUCTURE}
            onChange={setStructureId}
          />
          <Group>
            <Button type="submit" disabled={blueprintID === null}>
              Calculate
            </Button>
          </Group>
        </Stack>
      </form>
      {result !== null && <pre>{JSON.stringify(result, null, 2)}</pre>}
    </Stack>
  );
}

export default ResearchPage;
