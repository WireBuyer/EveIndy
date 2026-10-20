import { useState } from "react";
import { Button, Code } from "@mantine/core";

function Bom() {
  const [response, setResponse] = useState<string | null>(null);

  async function calculateBom() {
    setResponse(null);

    try {
      const result = await fetch("/api/", {
        headers: { Accept: "application/json" },
        cache: "no-store",
      });

      if (!result.ok) {
        throw new Error(`Request failed (${result.status})`);
      }

      setResponse(JSON.stringify(await result.json(), null, 2));
    } catch (error) {
      console.error(error);
    }
  }

  return (
    <>
      <Button onClick={calculateBom}>Calculate BOM</Button>
      {response !== null && (
        <Code block mt="lg">
          {response}
        </Code>
      )}
    </>
  );
}

export default Bom;
