import { Box, Container, Flex, NavLink, Paper, Stack } from "@mantine/core";
import { NavLink as RouterNavLink, Outlet } from "react-router";

function PlanLayout() {
  return (
    <Container size={1560}>
      <Flex
        direction={{ base: "column", sm: "row" }}
        gap="xl"
        align="flex-start"
      >
        <Paper
          component="nav"
          aria-label="Plan navigation"
          withBorder
          p="xs"
          w={{ base: "100%", sm: 180 }}
          style={{ flexShrink: 0 }}
        >
          <Stack gap={4}>
            <NavLink component={RouterNavLink} to="." end label="Plan" />
            <NavLink component={RouterNavLink} to="buy" label="Build / buy" />
            <NavLink component={RouterNavLink} to="edit" label="Build Config" />
            <NavLink
              component={RouterNavLink}
              to="shoppinglist"
              label="Shopping list"
            />
          </Stack>
        </Paper>
        <Box flex={1} miw={0} w="100%">
          <Outlet />
        </Box>
      </Flex>
    </Container>
  );
}

export default PlanLayout;
