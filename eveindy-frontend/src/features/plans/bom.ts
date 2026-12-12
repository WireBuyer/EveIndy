export type JobFees = {
  sccFee: number;
  systemFee: number;
  facilityTax: number;
  total: number;
};

// Matches the backend Activity enum names.
export type Activity =
  | "MANUFACTURING"
  | "RESEARCH_TIME"
  | "RESEARCH_MATERIAL"
  | "COPYING"
  | "INVENTION"
  | "REACTION";

export type BomNodeDto = {
  blueprintID: number;
  productID: number;
  activity: Activity;
  blueprintName: string;
  productName: string;
  // packaged m3 of one product unit
  productVolume: number;
  prints: number;
  me: number;
  te: number;
  runs: number;
  requiredQuantity: number;
  producedQuantity: number;
  timePerPrint: number;
  fees: JobFees;
  structureOverrideId: string | null;
};

export type MaterialTotal = {
  materialTypeID: number;
  materialName: string;
  groupID: number;
  // packaged m3 of one unit
  volume: number;
  quantity: number;
};

export type BomResponse = {
  builds: Record<number, BomNodeDto[]>;
  shoppingList: MaterialTotal[];
  totalFee: number;
  // Unit price by type ID for shopping list items and root products, from the plan's pricing profile
  // or the default (Jita: buy at sell, sell at sell). null means the hub has no orders for that item.
  prices: Record<number, number | null>;
};

// The totals below are null when any item they cover has no price,
// since a partial total would mislead.

// Cost of buying everything on the shopping list.
export function materialCost(bom: BomResponse): number | null {
  let cost = 0;
  for (const material of bom.shoppingList) {
    const price = bom.prices[material.materialTypeID];
    if (price == null) return null;
    cost += material.quantity * price;
  }
  return cost;
}

// What the root products sell for.
export function saleValue(bom: BomResponse): number | null {
  let value = 0;
  for (const build of bom.builds[0] ?? []) {
    const price = bom.prices[build.productID];
    if (price == null) return null;
    value += build.producedQuantity * price;
  }
  return value;
}

// Packaged m3 of all root products.
export function exportVolume(bom: BomResponse): number {
  let volume = 0;
  for (const build of bom.builds[0] ?? []) {
    volume += build.producedQuantity * build.productVolume;
  }
  return volume;
}

// Sale value minus job fees and material cost.
export function estimateProfit(bom: BomResponse): number | null {
  const sale = saleValue(bom);
  const materials = materialCost(bom);
  if (sale === null || materials === null) return null;
  return sale - materials - bom.totalFee;
}
