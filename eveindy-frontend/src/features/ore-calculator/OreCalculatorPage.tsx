import { useState } from "react";
import { Link } from "react-router";
import {
  Anchor,
  Box,
  Button,
  Container,
  Group,
  Modal,
  Paper,
  Stack,
  Text,
  Textarea,
  Title,
} from "@mantine/core";
import MaterialRequirements from "./MaterialRequirements";
import {
  createMineralRequirements,
  type MaterialRequirement,
} from "./mineralRequirements";
import OreCalculator from "./OreCalculator";

export default function OreCalculatorPage() {
  const [requirements, setRequirements] = useState<MaterialRequirement[]>(() =>
    createMineralRequirements([]),
  );
  const [importOpened, setImportOpened] = useState(false);
  const [paste, setPaste] = useState("");

  return (
    <Container size="xl">
      <Stack gap="lg">
        <Anchor component={Link} to="/" w="fit-content">
          Back to home
        </Anchor>
        <Paper withBorder p="md" radius="sm">
          <Stack gap="sm">
            <Group justify="space-between">
              <Box>
                <Title order={2} size="h4">
                  Mineral requirements
                </Title>
                <Text size="xs" c="dimmed">
                  Enter the quantities you need, or paste a material list.
                </Text>
              </Box>
              <Button
                size="xs"
                variant="default"
                onClick={() => setImportOpened(true)}
              >
                Paste list
              </Button>
              {/* paste list modal */}
              <Modal
                opened={importOpened}
                onClose={() => setImportOpened(false)}
                title="Paste mineral requirements"
              >
                <Stack gap="sm">
                  <Textarea
                    label="One material and quantity per line"
                    placeholder={
                      "Tritanium 1000000\nPyerite 250000\nMexallon 80000"
                    }
                    minRows={6}
                    value={paste}
                    onChange={(event) => setPaste(event.currentTarget.value)}
                  />
                  <Button
                    disabled={!paste.trim()}
                    onClick={() => {
                      console.log("Import mineral requirements", paste);
                      setImportOpened(false);
                    }}
                  >
                    Import list
                  </Button>
                </Stack>
              </Modal>
            </Group>
            <MaterialRequirements
              requirements={requirements}
              onChange={setRequirements}
            />
          </Stack>
        </Paper>
        {/* TODO: supply this from a settings picker */}
        <OreCalculator requirements={requirements} structure="tatara" />
      </Stack>
    </Container>
  );
}
