For hiding metadata, use DTOs at the API boundary:

- `BomNode`: internal calculated build, holding full PrintMetadata, resolved settings, and calculated quantities.
- `BomResult`: service result containing builds grouped by depth and the shopping list.
- `BomNodeDto`: frontend fields selected from each retained node by `BomNodeDto.from(BomNode)`, with metadata fields flattened.
- `BomResultDto`: Map<Integer, List<BomNodeDto>> builds and the shopping list, converted by `BomResultDto.from(BomResult)`.

Internal result shapes in `bom.domain` (alongside `MaterialTotal`):

```java
record BomNode(
    PrintMetadata metadata,
    int me,
    int te,
    long runs,
    int prints,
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

`materialTotals` remains the working accumulation map. Built requirements are captured in nodes; bought components and unbuildable materials go into `shoppingList` using the existing `MaterialTotal` fields: material ID, name, group ID, and quantity. The group ID is loaded with each material input from the existing `invTypes` join and retained when totals are merged. Grouping and sorting by group ID are not implemented yet.

`BomController` returns `BomResultDto.from(bomService.calculateBom())`. Mapping lives in the DTO records, with no separate mapper class. It reads the retained nodes in `BomResult.builds()` once, preserving depth keys and node order with a `LinkedHashMap`, without queries or recalculation. `BomNodeDto` exposes blueprint and product IDs and names, activity ID, resolved settings, quantities, and per-print whole seconds. Catalog fields `activityTime` and `outputPerRun` remain internal. The shopping list passes through the existing `MaterialTotal` entries with their material ID, name, group ID, and quantity.
