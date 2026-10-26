import { useState } from "react";
import {
  Container,
  Grid,
  Select,
  SimpleGrid,
  Title,
} from "@mantine/core";
import BlueprintsForm from "./BlueprintsForm";

function PlanPage() {
  const [manufacturing, setManufacturing] = useState<string | null>(null);
  const [reactions, setReactions] = useState<string | null>(null);

  return (
    <Container size="xl">
      <Grid gap="xl">
        <Grid.Col span={{ base: 12, xl: 7 }} order={{ base: 2, xl: 1 }}>
          <BlueprintsForm />
        </Grid.Col>
        <Grid.Col span={{ base: 12, xl: 5 }} order={{ base: 1, xl: 2 }}>
          <section>
            <Title order={2} size="h4" mb="md">
              Default Structures
            </Title>
            <SimpleGrid cols={2} spacing="sm">
              <Select
                label="Manufacturing"
                name="manufacturing"
                placeholder="Select"
                value={manufacturing}
                onChange={setManufacturing}
                data={[]}
              />
              <Select
                label="Reactions"
                name="reactions"
                placeholder="Select"
                value={reactions}
                onChange={setReactions}
                data={[]}
              />
            </SimpleGrid>
          </section>
        </Grid.Col>
      </Grid>
    </Container>
  );
}

export default PlanPage;
