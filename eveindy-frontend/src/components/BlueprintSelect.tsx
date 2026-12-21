import { useMemo } from "react";
import { Select, type ComboboxItem, type OptionsFilter } from "@mantine/core";
import type { BlueprintOption } from "../lib/blueprintsApi";

type BlueprintSelectProps = {
  blueprints: BlueprintOption[];
  value: number | null;
  onChange: (value: number | null) => void;
  disabled?: boolean;
};

function toWords(text: string) {
  return text.toLowerCase().split(/\s+/).filter(Boolean);
}

// Each search word must start some word of the blueprint name, in any order.
// Names that start with the whole search come first.
// An empty search shows nothing, so the list only opens once the user types.
const blueprintFilter: OptionsFilter<number> = ({ options, search, limit }) => {
  const items = options as ComboboxItem<number>[];
  const query = search.trim().toLowerCase();
  if (!query) return [];

  const searchWords = toWords(query);
  const startsWithQuery = (item: ComboboxItem<number>) =>
    item.label.toLowerCase().startsWith(query);
  return items
    .filter((item) => {
      const nameWords = toWords(item.label);
      return searchWords.every((searchWord) =>
        nameWords.some((word) => word.startsWith(searchWord)),
      );
    })
    .sort((a, b) => Number(startsWithQuery(b)) - Number(startsWithQuery(a)))
    .slice(0, limit);
};

// Searchable picker for blueprints, shared by the plan and research pages.
function BlueprintSelect({
  blueprints,
  value,
  onChange,
  disabled,
}: BlueprintSelectProps) {
  const data = useMemo(
    () =>
      blueprints.map((blueprint) => ({
        value: blueprint.blueprintID,
        label: blueprint.blueprintName,
      })),
    [blueprints],
  );

  // with no nothingFoundMessage, mantine hides the list whenever it's empty
  return (
    <Select<number>
      label="Blueprint"
      placeholder="Search blueprints"
      data={data}
      value={value}
      onChange={onChange}
      disabled={disabled}
      filter={blueprintFilter}
      limit={50}
      searchable
      rightSection={null}
      w={430}
      maw="100%"
    />
  );
}

export default BlueprintSelect;
