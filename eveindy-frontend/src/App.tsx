import {
  Box,
  Button,
  Divider,
  Group,
  MantineProvider,
  Text,
  ThemeIcon,
} from "@mantine/core";
import "@mantine/core/styles.css";
import Plans from "./Plans";

function App() {
  return (
    <MantineProvider defaultColorScheme="dark">
      <Box miw={360}>
        <header>
          <Group justify="space-between" px="lg" py="md">
            <Group gap="sm">
              <ThemeIcon>E</ThemeIcon>
              <Text>Eveindy</Text>
            </Group>
            <Button onClick={() => console.log("login")}>Login</Button>
          </Group>
          <Divider />
        </header>
        <Box component="main" p="lg">
          <Plans />
        </Box>
      </Box>
    </MantineProvider>
  );
}

export default App;
