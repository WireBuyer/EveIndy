For hiding metadata, use DTOs at the API boundary:

- `BomNode`: internal calculated build, holding full PrintMetadata, resolved settings, and calculated quantities.
- `BomResult`: service result containing builds grouped by depth and the shopping list.
- `BomNodeDto` (later): only the fields the frontend needs, selected from each retained node.
- `BomResponse` (later): Map<Integer, List<BomNodeDto>> builds and the shopping list.

Internal result shapes:

```java
record BomNode(
    PrintMetadata metadata,
    int prints,
    int me,
    int te,
    long runs,
    long requiredQuantity,
    long producedQuantity,
    long timePerPrint
) {}

record BomResult(
    Map<Integer, List<BomNode>> builds,
    List<MaterialTotal> shoppingList
) {}
```

The `builds` key is the depth: roots use `0`, and built children use their product's maximum depth from `depths`. Depth is not repeated in each node.

`runs` is per print; `producedQuantity` is runs multiplied by prints and output per run. Root required quantities equal their requested output; child required quantities retain the accumulated requirement before rounding production.

`PrintMetadata.activityTime` is the base seconds per run, loaded with the catalog data at startup. `timePerPrint` stores `ceil(runs × activityTime × timeFactor)` as whole seconds for one print. Manufacturing applies blueprint TE; reactions ignore it. Roots use their own TE, while children use the local `int te = 0` default unless an override supplies a value, including zero. Print count is not multiplied into time. Structure time bonuses remain deferred.

The printer omits zero units, leaves zero durations blank, and uses 365 days per displayed year.

`materialTotals` remains the working accumulation map. Built requirements are captured in nodes; bought components and unbuildable materials go into `shoppingList` using the existing `MaterialTotal` fields: material ID, name, and quantity.

Later, DTO mapping will read the retained nodes in `BomResult.builds()` without recalculating the BOM. DTOs and endpoint responses are not implemented yet.
