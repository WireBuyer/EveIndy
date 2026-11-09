import { useEffect, useState } from "react";
import {
  Anchor,
  Box,
  Button,
  Card,
  CloseButton,
  Group,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { Link, useNavigate } from "react-router";
import { ApiError, isRequestCancelled } from "../../lib/api";
import { useAuth } from "../auth/auth";
import StructureForm from "./StructureForm";
import {
  deleteStructure,
  getStructures,
  type StructureSummary,
} from "./structuresApi";

function UserStructures() {
  const [structures, setStructures] = useState<StructureSummary[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [creating, setCreating] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();

    getStructures(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setStructures(data);
      })
      .catch((error: unknown) => {
        if (isRequestCancelled(error, controller.signal)) return;
        if (!(error instanceof ApiError)) console.error(error);
        setFailed(true);
      });

    return () => controller.abort();
  }, []);

  async function removeStructure(id: string) {
    if (deletingId !== null) return;
    setDeletingId(id);
    try {
      await deleteStructure(id);
      setStructures(
        (current) =>
          current?.filter((structure) => structure.id !== id) ?? null,
      );
    } catch (error) {
      if (!(error instanceof ApiError)) console.error(error);
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <Stack>
      {creating ? (
        <StructureForm
          onSaved={(structure) => {
            void navigate(`/structures/${encodeURIComponent(structure.id)}/`);
          }}
          onCancel={() => setCreating(false)}
        />
      ) : (
        <Button
          onClick={() => setCreating(true)}
          style={{ alignSelf: "flex-start" }}
        >
          Add structure
        </Button>
      )}
      {failed ? (
        <Text>Could not load structures.</Text>
      ) : structures === null ? (
        <Text role="status">Loading structures...</Text>
      ) : structures.length === 0 ? (
        <Text>No structures yet.</Text>
      ) : (
        structures.map((structure) => (
          <Card key={structure.id} withBorder padding={0}>
            <Group gap={0} wrap="nowrap" align="flex-start">
              <Box
                component={Link}
                to={`/structures/${encodeURIComponent(structure.id)}/`}
                flex={1}
                miw={0}
                p="md"
                style={{ color: "inherit", textDecoration: "none" }}
              >
                <Text fw={500}>{structure.name}</Text>
              </Box>
              <CloseButton
                m="xs"
                size="sm"
                aria-label={`Delete structure ${structure.name}`}
                aria-busy={deletingId === structure.id}
                disabled={deletingId !== null}
                onClick={() => {
                  void removeStructure(structure.id);
                }}
              />
            </Group>
          </Card>
        ))
      )}
    </Stack>
  );
}

function StructuresPage() {
  const { user, isLoading } = useAuth();

  return (
    <Stack>
      <Anchor component={Link} to="/" w="fit-content">
        Back to home
      </Anchor>
      <Title order={1}>Structures</Title>
      {!isLoading &&
        (user ? (
          <UserStructures key={user.avatarUrl} />
        ) : (
          <Text>Sign in to view your structures.</Text>
        ))}
    </Stack>
  );
}

export default StructuresPage;
