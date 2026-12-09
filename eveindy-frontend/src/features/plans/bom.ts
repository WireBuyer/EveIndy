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
  quantity: number;
};

export type BomResponse = {
  builds: Record<number, BomNodeDto[]>;
  shoppingList: MaterialTotal[];
  totalFee: number;
  // Unit price by type ID for shopping list items and root products, from the plan's pricing profile
  // or the default (Jita: buy at sell, sell at buy). null means the hub has no orders for that item.
  prices: Record<number, number | null>;
};
