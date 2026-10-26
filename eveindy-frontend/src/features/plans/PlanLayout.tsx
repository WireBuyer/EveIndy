import { useState } from "react";
import { Box, Container, Divider, Group, Select, Stack } from "@mantine/core";
import {
  NavLink,
  Outlet,
  useLocation,
  useMatch,
  useNavigate,
  useNavigation,
  useParams,
} from "react-router";
import PageLoading from "../../pages/PageLoading";
import type { BomNodeDto } from "./bom";
import {
  editBuildSetting, getSettingsError,
  type SettingsField, type PendingSettings, type RootUpdates, type PrintOverrides,
} from "./buildSettings";
import { sampleRoots, sampleLayers, sampleShoppingList } from "./sampleBom";
import styles from "./PlanLayout.module.css";

const samplePlans = [
  { label: "Sample plan 1", value: "1" },
  { label: "Sample plan 2", value: "2" },
];

function PlanDashboard({ planId }: { planId: string | undefined }) {
  const [roots, setRoots] = useState(sampleRoots);
  const [layers] = useState(sampleLayers);
  const [shoppingList] = useState(sampleShoppingList);
  const [rootUpdates, setRootUpdates] = useState<RootUpdates>({});
  const [printOverrides, setPrintOverrides] = useState<PrintOverrides>({});
  const navigate = useNavigate();
  const navigation = useNavigation();
  const { pathname } = useLocation();
  const view = useMatch("/oldplan/:planId/:view")?.params.view;
  const selectedPlan = samplePlans.find((plan) => plan.value === planId);
  const pendingChanges: PendingSettings[] = [
    ...Object.values(rootUpdates), ...Object.values(printOverrides),
  ];
  const hasInvalidChanges = pendingChanges.some((settings) =>
    (["me", "te", "runs", "prints"] as const).some((field) => {
      const value = settings[field];
      return value !== undefined && getSettingsError(field, value);
    }),
  );

  function selectPlan(value: string | null) {
    if (!value || value === planId) return;
    navigate(`/oldplan/${encodeURIComponent(value)}${view ? `/${view}` : "/"}`);
  }

  function removeRoot(id: number) {
    setRoots((current) => current.filter((root) => root.blueprintID !== id));
    setRootUpdates((current) => {
      const changes = { ...current };
      delete changes[id];
      return changes;
    });
  }

  function updateBuildSetting(
    layer: number, build: BomNodeDto, field: SettingsField, value: number | string,
  ) {
    const setChanges = layer === 0 ? setRootUpdates : setPrintOverrides;
    setChanges((current: RootUpdates) => editBuildSetting(current, layer, build, field, value));
  }

  function discardChanges() {
    setRootUpdates({});
    setPrintOverrides({});
  }

  function applyChanges() {
    if (hasInvalidChanges || pendingChanges.length === 0) return;
    const body = {
      rootUpdates: Object.values(rootUpdates),
      printOverrides: Object.values(printOverrides),
    };
    console.log({ planId, body });
  }

  return (
    <Container>
      <Stack gap="lg">
        <Select
          label="Plan"
          placeholder="Select a plan"
          data={samplePlans}
          value={selectedPlan?.value ?? null}
          onChange={selectPlan}
          allowDeselect={false}
          w={240}
          maw="100%"
        />
        <Box component="nav" aria-label="Plan views">
          <Group gap="md">
            <NavLink to={view ? "." : pathname} end className={styles.link}>
              Plan
            </NavLink>
            <NavLink to="edit" className={styles.link}>
              Edit
            </NavLink>
            <NavLink to="shopping" className={styles.link}>
              Shopping list
            </NavLink>
          </Group>
          <Divider />
        </Box>
        <Box pos="relative" mih={240}>
          {navigation.state !== "idle" ? (
            <PageLoading />
          ) : (
            <Outlet context={{
              roots, layers, shoppingList, rootUpdates, printOverrides,
              hasInvalidChanges,
              onRemoveRoot: removeRoot,
              onBuildSettingChange: updateBuildSetting,
              onApplyChanges: applyChanges,
              onDiscardChanges: discardChanges,
            }} />
          )}
        </Box>
      </Stack>
    </Container>
  );
}

function PlanLayout() {
  const { planId } = useParams<{ planId: string }>();
  return <PlanDashboard key={planId} planId={planId} />;
}

export default PlanLayout;
