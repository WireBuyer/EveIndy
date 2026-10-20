import { useState, type SubmitEvent } from "react";
import {
  Button,
  Container,
  Grid,
  Group,
  Select,
  SimpleGrid,
  TextInput,
  Title,
} from "@mantine/core";
import BlueprintsForm, { type Blueprints } from "./BlueprintsForm";

function Plans() {
  const [blueprints, setBlueprints] = useState<Blueprints>({});

  function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    console.log({
      ...Object.fromEntries(new FormData(event.currentTarget)),
      blueprints,
    });
  }

  return (
    <Container>
      <Title mb="md">Plans</Title>
      <form id="plan-form" onSubmit={handleSubmit}>
        <Group align="flex-end">
          <TextInput
            label="Plan name"
            name="planName"
            placeholder="Enter a plan name"
            w={240}
          />
          <Button type="submit">Submit</Button>
        </Group>
      </form>

      <Grid mt="xl" gap="xl">
        <Grid.Col span={{ base: 12, xl: 8 }} order={{ base: 2, xl: 1 }}>
          <BlueprintsForm
            blueprints={blueprints}
            setBlueprints={setBlueprints}
          />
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
                data={[
                  { label: "Sample reaction structure", value: "reaction-1" },
                ]}
              />
            </SimpleGrid>
          </section>
        </Grid.Col>
      </Grid>
    </Container>
  );
}

export default Plans;
