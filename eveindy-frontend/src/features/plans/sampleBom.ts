import type { BomNodeDto, MaterialTotal } from "./bom";

export const sampleRoots: BomNodeDto[] = [
  {
    blueprintID: 1, productID: 1, activityID: 1,
    blueprintName: "Blueprint 1", productName: "Blueprint 1",
    me: 0, te: 0, runs: 1, prints: 1,
    requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
  },
  {
    blueprintID: 2, productID: 2, activityID: 1,
    blueprintName: "Blueprint 2", productName: "Blueprint 2",
    me: 0, te: 0, runs: 1, prints: 1,
    requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
  },
];

export const sampleLayers: Record<number, BomNodeDto[]> = {
  1: [
    {
      blueprintID: 101, productID: 101, activityID: 1,
      blueprintName: "Blueprint 101", productName: "Blueprint 101",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 102, productID: 102, activityID: 1,
      blueprintName: "Blueprint 102", productName: "Blueprint 102",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 103, productID: 103, activityID: 1,
      blueprintName: "Blueprint 103", productName: "Blueprint 103",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 104, productID: 104, activityID: 1,
      blueprintName: "Blueprint 104", productName: "Blueprint 104",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 105, productID: 105, activityID: 1,
      blueprintName: "Blueprint 105", productName: "Blueprint 105",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
  ],
  2: [
    {
      blueprintID: 201, productID: 201, activityID: 1,
      blueprintName: "Blueprint 201", productName: "Blueprint 201",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 202, productID: 202, activityID: 1,
      blueprintName: "Blueprint 202", productName: "Blueprint 202",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 203, productID: 203, activityID: 1,
      blueprintName: "Blueprint 203", productName: "Blueprint 203",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
    {
      blueprintID: 204, productID: 204, activityID: 1,
      blueprintName: "Blueprint 204", productName: "Blueprint 204",
      me: 0, te: 0, runs: 1, prints: 1,
      requiredQuantity: 0, producedQuantity: 0, timePerPrint: 0,
    },
  ],
};

export const sampleShoppingList: MaterialTotal[] = [];

