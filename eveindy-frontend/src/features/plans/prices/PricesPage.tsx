import {
  Group,
  NumberFormatter,
  NumberInput,
  Paper,
  SegmentedControl,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { useRouteLoaderData } from "react-router";
import type { BomResponse } from "../bom";
import type { Plan } from "../planLoader";

type PriceSource = "BUY" | "SELL" | "SPLIT";

const PRICE_SOURCES = [
  { label: "Buy", value: "BUY" },
  { label: "Sell", value: "SELL" },
  { label: "Split", value: "SPLIT" },
];

type PricingSources = {
  purchaseSource: PriceSource;
  saleSource: PriceSource;
};

// Used when the plan has no pricing profile: buy at Jita sell, sell at Jita sell.
// Must match the backend's PricingSettings.DEFAULT.
const DEFAULT_SOURCES: PricingSources = {
  purchaseSource: "SELL",
  saleSource: "SELL",
};

function getPricingSources(plan: Plan): PricingSources {
  if (plan.pricingProfileId === null) return DEFAULT_SOURCES;
  // TODO: use the plan's pricing profile once it is loaded
  return DEFAULT_SOURCES;
}

// Fixed widths so the header and every row line up.
const COLUMN_WIDTHS = {
  name: 240,
  source: 180,
  price: 200,
  total: 200,
};

type PriceRowProps = {
  name: string;
  // undefined when the item is not in the prices map, null when the hub has no orders
  price: number | null | undefined;
  quantity: number;
  defaultSource: PriceSource;
  // locked when the plan has no pricing profile, since the defaults can't be changed
  sourceLocked: boolean;
};

function PriceRow({
  name,
  price,
  defaultSource,
  quantity,
  sourceLocked,
}: PriceRowProps) {
  return (
    <Group wrap="nowrap">
      <Text w={COLUMN_WIDTHS.name}>{name}</Text>
      {/* TODO: save the chosen source; for now it only logs */}
      <SegmentedControl
        aria-label={`${name} price source`}
        data={PRICE_SOURCES}
        defaultValue={defaultSource}
        size="xs"
        w={COLUMN_WIDTHS.source}
        disabled={sourceLocked}
        onChange={(source) => console.log(name, source)}
      />
      <NumberInput
        aria-label={`${name} price`}
        value={price ?? ""}
        placeholder="No price"
        readOnly
        thousandSeparator=","
        decimalScale={2}
        suffix=" ISK"
        hideControls
        w={COLUMN_WIDTHS.price}
      />
      <Text w={COLUMN_WIDTHS.total} c={price == null ? "dimmed" : undefined}>
        {price == null ? (
          "No price"
        ) : (
          <NumberFormatter
            value={Math.round(quantity * price)}
            thousandSeparator=","
            suffix=" ISK"
          />
        )}
      </Text>
    </Group>
  );
}

function PriceHeader() {
  return (
    <Group wrap="nowrap">
      <Text w={COLUMN_WIDTHS.name} size="sm" fw={500}>
        Item
      </Text>
      <Text w={COLUMN_WIDTHS.source} size="sm" fw={500}>
        Source
      </Text>
      <Text w={COLUMN_WIDTHS.price} size="sm" fw={500}>
        Unit price
      </Text>
      <Text w={COLUMN_WIDTHS.total} size="sm" fw={500}>
        Total
      </Text>
    </Group>
  );
}

function PricesPage() {
  const bom = useRouteLoaderData<BomResponse>("bom")!;
  const plan = useRouteLoaderData<Plan>("plan")!;
  const sources = getPricingSources(plan);
  const sourceLocked = plan.pricingProfileId === null;
  const sold = bom.builds[0] ?? [];
  const bought = bom.shoppingList;

  return (
    <Stack gap="lg">
      <Title order={2} size="h4">
        Prices
      </Title>
      <Paper withBorder p="md" radius="sm">
        <Title order={3} size="h5" mb="sm">
          Sell
        </Title>
        <Stack gap="xs">
          <PriceHeader />
          {sold.map((build) => (
            <PriceRow
              key={build.blueprintID}
              name={build.productName}
              price={bom.prices[build.productID]}
              defaultSource={sources.saleSource}
              quantity={build.producedQuantity}
              sourceLocked={sourceLocked}
            />
          ))}
        </Stack>
      </Paper>
      <Paper withBorder p="md" radius="sm">
        <Title order={3} size="h5" mb="sm">
          Buy
        </Title>
        <Stack gap="xs">
          <PriceHeader />
          {bought.map((material) => (
            <PriceRow
              key={material.materialTypeID}
              name={material.materialName}
              price={bom.prices[material.materialTypeID]}
              defaultSource={sources.purchaseSource}
              quantity={material.quantity}
              sourceLocked={sourceLocked}
            />
          ))}
        </Stack>
      </Paper>
    </Stack>
  );
}

export default PricesPage;
