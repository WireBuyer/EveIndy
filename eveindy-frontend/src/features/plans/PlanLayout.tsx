import {
  Anchor,
  Box,
  Container,
  Flex,
  NavLink,
  Paper,
  Stack,
} from "@mantine/core";
import { Link, NavLink as RouterNavLink, Outlet } from "react-router";

function PlanLayout() {
  return (
    <Container size={1800}>
      <Flex
        direction={{ base: "column", sm: "row" }}
        gap="xl"
        align="flex-start"
      >
        <Stack w={{ base: "100%", sm: 180 }} style={{ flexShrink: 0 }}>
          <Anchor component={Link} to="/plans/" w="fit-content">
            Back to plans
          </Anchor>
          <Paper component="nav" aria-label="Plan navigation" withBorder p="xs">
            <Stack gap={4}>
              <NavLink component={RouterNavLink} to="." end label="Plan" />
              <NavLink component={RouterNavLink} to="buy" label="Build / buy" />
              <NavLink
                component={RouterNavLink}
                to="ore"
                label="Ore calculator"
              />
              <NavLink component={RouterNavLink} to="prices" label="Prices" />
              <NavLink
                component={RouterNavLink}
                to="shoppinglist"
                label="Shopping list"
              />
            </Stack>
          </Paper>
        </Stack>
        <Box flex={1} miw={0} w="100%">
          <Outlet />
        </Box>
      </Flex>
    </Container>
  );
}

export default PlanLayout;
