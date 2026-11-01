import { Button, Title } from "@mantine/core";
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
      <Button
        type="button"
        onClick={() =>
          navigator.clipboard.writeText(
            shoppingList
              .map(
                (material) =>
                  `${material.materialName} ${material.quantity.toLocaleString()}`,
              )
              .join("\n"),
          )
        }
      >
        Copy list
      </Button>
      {shoppingList.map((material) => (
        <div key={material.materialTypeID}>
          <span style={{ display: "inline-block", width: 240 }}>
            {material.materialName}
          </span>
          {material.quantity.toLocaleString()}
        </div>
      ))}
    </>
  );
}

export default ShoppingListPage;
