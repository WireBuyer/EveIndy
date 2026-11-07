import { Box, Divider, Group, Text, ThemeIcon } from "@mantine/core";
import { Link, Outlet } from "react-router";
import LoginArea from "./features/auth/LoginArea";

function App() {
  return (
    <Box
      miw={360}
      mih="100dvh"
      style={{ display: "flex", flexDirection: "column" }}
    >
      <header>
        <Group justify="space-between" px="lg" py="md">
          <Group gap="sm">
            <ThemeIcon>E</ThemeIcon>
            <Text component={Link} to="/plans/" c="inherit">
              Eveindy
            </Text>
          </Group>
          <LoginArea />
        </Group>
      </header>
      <Divider />
      <Box component="main" p="lg" style={{ flex: 1, position: "relative" }}>
        <Outlet />
      </Box>
    </Box>
  );
}

export default App;
