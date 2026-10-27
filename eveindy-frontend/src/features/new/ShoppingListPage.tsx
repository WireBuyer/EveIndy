import { Fragment } from "react";
import { SimpleGrid, Title } from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import type { BomResponse } from "../plans/bom";

function ShoppingListPage() {
  const data = useRouteLoaderData<BomResponse>("bom");
  const shoppingList = data?.shoppingList ?? [];

  return (
    <>
      <Title order={2} size="h4">
        Shopping list
      </Title>
      <SimpleGrid cols={2} w="fit-content" spacing="xs">
        {shoppingList.map((material) => (
          <Fragment key={material.materialTypeID}>
            <span>{material.materialName}</span>
            <span>{material.quantity.toLocaleString()}</span>
          </Fragment>
        ))}
      </SimpleGrid>
    </>
  );
}

export default ShoppingListPage;
