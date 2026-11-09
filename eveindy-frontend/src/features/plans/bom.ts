export type JobFees = {
  sccFee: number;
  systemFee: number;
  facilityTax: number;
  total: number;
};

export type BomNodeDto = {
  blueprintID: number;
  productID: number;
  activityID: number;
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
};
