import { useState, type SubmitEvent } from "react";
import { useOutletContext, useParams } from "react-router";
import {
  Button,
  Grid,
  Group,
  Select,
  SimpleGrid,
  TextInput,
  Title,
} from "@mantine/core";
import BlueprintsForm, { type BlueprintsFormProps } from "./BlueprintsForm";

function Plans() {
  const { planId } = useParams<{ planId: string }>();
  const { roots, onRemoveRoot } = useOutletContext<BlueprintsFormProps>();
  const [planName, setPlanName] = useState("");
  const [manufacturing, setManufacturing] = useState<string | null>(null);
  const [reactions, setReactions] = useState<string | null>(null);

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    console.log({
      ...Object.fromEntries(new FormData(event.currentTarget)),
      blueprints: roots,
      ...(planId !== undefined ? { planId } : {}),
    });
  }

  return (
    <>
      <Title mb="md">Plans</Title>
      <form id="plan-form" onSubmit={handleSubmit}>
        <Group align="flex-end">
          <TextInput
            label="Plan name"
            name="planName"
            placeholder="Enter a plan name"
            value={planName}
            onChange={(event) => setPlanName(event.currentTarget.value)}
            w={240}
          />
          <Button type="submit">Submit</Button>
        </Group>
      </form>

      <Grid mt="xl" gap="xl">
        <Grid.Col span={{ base: 12, xl: 8 }} order={{ base: 2, xl: 1 }}>
          <BlueprintsForm roots={roots} onRemoveRoot={onRemoveRoot} />
        </Grid.Col>
        <Grid.Col span={{ base: 12, xl: 4 }} order={{ base: 1, xl: 2 }}>
          <section>
            <Title order={2} size="h4" mb="md">
              Default Structures
            </Title>
            <SimpleGrid cols={2} spacing="sm">
              <Select
                label="Manufacturing"
                name="manufacturing"
                hiddenInputProps={{ form: "plan-form" }}
                placeholder="Select"
                value={manufacturing}
                onChange={setManufacturing}
                data={[
                  {
                    label: "Sample manufacturing structure",
                    value: "manufacturing-1",
                  },
                ]}
              />
              <Select
                label="Reactions"
                name="reactions"
                hiddenInputProps={{ form: "plan-form" }}
                placeholder="Select"
                value={reactions}
                onChange={setReactions}
                data={[
                  { label: "Sample reaction structure", value: "reaction-1" },
                ]}
              />
            </SimpleGrid>
          </section>
        </Grid.Col>
      </Grid>
    </>
  );
}

export default Plans;
