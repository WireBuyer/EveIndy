import { useState, type SubmitEvent } from "react";
import { useParams, useRevalidator, useRouteLoaderData } from "react-router";
import {
  Button,
  CloseButton,
  Group,
  Image,
  Stack,
  Text,
  TextInput,
  Title,
} from "@mantine/core";
import { getXsrfToken } from "../auth/auth";
import type { PlanResponse } from "./planLoader";

function BlueprintsArea() {
  const plan = useRouteLoaderData<PlanResponse>("plan-details");
  const roots = plan?.rootPrints ?? [];
  const revalidator = useRevalidator();
  const [blueprintName, setBlueprintName] = useState("");
  const [duplicateError, setDuplicateError] = useState(false);
  const { planId } = useParams<{ planId: string }>();
  const name = blueprintName.trim();

  async function addBlueprint(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const duplicate = roots.some(
      (root) => root.blueprintName.toLowerCase() === name.toLowerCase(),
    );
    setDuplicateError(duplicate);
    if (!planId || !name || duplicate) return;

    const token = getXsrfToken();
    if (!token) {
      console.log("error");
      return;
    }

    try {
      const response = await fetch(
        `/api/plan/${encodeURIComponent(planId)}/root-prints`,
        {
          method: "POST",
          credentials: "include",
          headers: { "X-XSRF-TOKEN": token },
          body: name,
        },
      );
      if (response.ok) {
        setBlueprintName("");
        await revalidator.revalidate();
      } else {
        console.log("error");
      }
    } catch {
      console.log("error");
    }
  }

  async function deleteBlueprint(id: number) {
    if (!planId) return;

    const token = getXsrfToken();
    if (!token) {
      console.log("error");
      return;
    }

    try {
      const response = await fetch(
        `/api/plan/${encodeURIComponent(planId)}/root-prints/${id}`,
        {
          method: "DELETE",
          credentials: "include",
          headers: { "X-XSRF-TOKEN": token },
        },
      );
      if (response.ok) {
        await revalidator.revalidate();
      } else {
        console.log("error");
      }
    } catch {
      console.log("error");
    }
  }

  return (
    <section>
      <Title order={2} size="h4" mb="md">
        Blueprints
      </Title>
      <form onSubmit={addBlueprint}>
        <TextInput
          label="Blueprint"
          name="blueprintName"
          placeholder="Enter a blueprint"
          value={blueprintName}
          onChange={(event) => {
            setBlueprintName(event.currentTarget.value);
            setDuplicateError(false);
          }}
          error={
            duplicateError ? "This blueprint is already in the plan" : undefined
          }
          w={430}
          maw="100%"
          mih={80}
          styles={{ wrapper: { flex: 1, minWidth: 0 } }}
          inputContainer={(input) => (
            <Group align="flex-start" gap="sm" wrap="nowrap">
              {input}
              <Button type="submit" disabled={!name}>
                Add
              </Button>
            </Group>
          )}
        />
      </form>
      <Stack role="list" gap="xs" mt="md" w={520} maw="100%">
        {roots.map((root) => (
          <Group
            key={root.blueprintID}
            role="listitem"
            justify="space-between"
            wrap="nowrap"
            px="sm"
            py="xs"
            style={{ border: "1px solid var(--mantine-color-default-border)" }}
          >
            <Group gap="sm" wrap="nowrap" flex={1} miw={0}>
              <Image
                src={`https://images.evetech.net/types/${root.blueprintID}/bp`}
                w={64}
                h={64}
                style={{ flexShrink: 0 }}
              />
              <Text>{root.blueprintName}</Text>
            </Group>
            <CloseButton
              aria-label={`Remove ${root.blueprintName}`}
              onClick={() => deleteBlueprint(root.blueprintID)}
            />
          </Group>
        ))}
      </Stack>
    </section>
  );
}

export default BlueprintsArea;
