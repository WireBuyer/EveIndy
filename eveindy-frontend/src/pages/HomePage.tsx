import { Card, SimpleGrid, Stack, Text, Title } from "@mantine/core";
import { Link } from "react-router";

function HomePage() {
  return (
    <Stack>
      <Title order={1}>Home</Title>
      <SimpleGrid cols={{ base: 1, sm: 2 }}>
        <Card component={Link} to="/plans/" withBorder padding="lg">
          <Text fw={600}>Plans</Text>
          <Text size="sm" c="dimmed">
            View your industry plans.
          </Text>
        </Card>
        <Card component={Link} to="/structures/" withBorder padding="lg">
          <Text fw={600}>Structures</Text>
          <Text size="sm" c="dimmed">
            View structure profiles.
          </Text>
        </Card>
        <Card component={Link} to="/research/" withBorder padding="lg">
          <Text fw={600}>Research</Text>
          <Text size="sm" c="dimmed">
            Research calculator.
          </Text>
        </Card>
        <Card component={Link} to="/ore-calculator/" withBorder padding="lg">
          <Text fw={600}>Ore calculator</Text>
          <Text size="sm" c="dimmed">
            Mineral to ore calculator.
          </Text>
        </Card>
      </SimpleGrid>
    </Stack>
  );
}

export default HomePage;
