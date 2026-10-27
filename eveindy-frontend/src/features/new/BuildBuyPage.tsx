import { Title } from "@mantine/core";
import { useRevalidator } from "react-router";

function BuildBuyPage() {
  const revalidator = useRevalidator();

  return (
    <>
      <Title order={2} size="h4">
        Build / buy
      </Title>
      <button type="button" onClick={() => revalidator.revalidate()}>
        Run loader
      </button>
    </>
  );
}

export default BuildBuyPage;
