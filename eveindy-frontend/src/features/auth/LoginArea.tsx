import {
  Avatar,
  Button,
  Group,
  Loader,
  Menu,
  Text,
  UnstyledButton,
} from "@mantine/core";
import { useAuth } from "./auth";

function LoginArea() {
  const { user, isLoggedIn, isLoading, isLoggingOut, logout } = useAuth();

  if (isLoading) {
    return (
      <Loader size="sm" role="status" aria-label="Checking login status" />
    );
  }

  if (!isLoggedIn || !user) {
    return (
      <Button component="a" href="/api/login/oauth2/authorization/eveonline">
        Login
      </Button>
    );
  }

  return (
    <Menu>
      <Menu.Target>
        <UnstyledButton>
          <Group gap="xs">
            <Avatar src={user.avatarUrl} alt={user.name} radius="xl" />
            <Text>{user.name}</Text>
          </Group>
        </UnstyledButton>
      </Menu.Target>
      <Menu.Dropdown>
        <Menu.Item onClick={logout} disabled={isLoggingOut}>
          Log out
        </Menu.Item>
      </Menu.Dropdown>
    </Menu>
  );
}

export default LoginArea;
