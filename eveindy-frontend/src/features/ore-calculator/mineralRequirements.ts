export type MaterialRequirement = {
  materialTypeID: number;
  materialName: string;
  quantity: number;
};

const minerals = [
  { materialTypeID: 34, materialName: "Tritanium" },
  { materialTypeID: 35, materialName: "Pyerite" },
  { materialTypeID: 36, materialName: "Mexallon" },
  { materialTypeID: 37, materialName: "Isogen" },
  { materialTypeID: 38, materialName: "Nocxium" },
  { materialTypeID: 39, materialName: "Zydrine" },
  { materialTypeID: 40, materialName: "Megacyte" },
  { materialTypeID: 11399, materialName: "Morphite" },
];

export function createMineralRequirements(
  materials: MaterialRequirement[],
): MaterialRequirement[] {
  const quantities = new Map(
    minerals.map((mineral) => [mineral.materialTypeID, 0]),
  );
  for (const material of materials) {
    if (quantities.has(material.materialTypeID)) {
      quantities.set(material.materialTypeID, material.quantity);
    }
  }
  return minerals.map((mineral) => ({
    ...mineral,
    quantity: quantities.get(mineral.materialTypeID)!,
  }));
}
