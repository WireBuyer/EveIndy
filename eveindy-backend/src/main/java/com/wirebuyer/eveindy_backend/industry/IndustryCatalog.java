package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.domain.RigEffect;
import com.wirebuyer.eveindy_backend.industry.domain.ScienceRigEffect;
import com.wirebuyer.eveindy_backend.industry.repo.IndustryRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.*;

// Immutable reference-data lookups shared by industry features.
@Component
public class IndustryCatalog {
    private final Map<String, Integer> nameToTypeId;
    private final Map<Integer, PrintMetadata> blueprintIdToMetadata;
    private final Map<Integer, PrintMetadata> productIdToMetadata;
    private final Map<Integer, Map<Integer, List<MaterialInput>>> materialsForPrint;
    private final Map<Integer, Double> adjustedPrices;
    private final Map<Integer, Map<Integer, Double>> systemIndexes;
    private final Map<RigBonusKey, Set<Integer>> rigAffectedGroups;
    private final Set<RigBonusKey> scienceRigEffects;
    private final Map<Integer, Integer> rigMetaGroups;

    public IndustryCatalog(IndustryRepository industryRepository, JsonMapper jsonMapper) throws IOException {
        Map<String, Integer> typeIDs = new HashMap<>();
        Map<Integer, PrintMetadata> printMetadata = new LinkedHashMap<>();
        for (PrintMetadata metadata : industryRepository.loadPrintMetadata()) {
            typeIDs.put(metadata.blueprintName(), metadata.blueprintID());
            typeIDs.put(metadata.productName(), metadata.productID());
            printMetadata.put(metadata.blueprintID(), metadata);
        }
        this.nameToTypeId = Map.copyOf(typeIDs);
        this.blueprintIdToMetadata = Collections.unmodifiableMap(printMetadata);

        Map<Integer, PrintMetadata> productMetadata = new HashMap<>();
        for (PrintMetadata metadata : printMetadata.values()) {
            productMetadata.put(metadata.productID(), metadata);
        }
        this.productIdToMetadata = Map.copyOf(productMetadata);

        Map<Integer, Map<Integer, List<MaterialInput>>> materials = new HashMap<>();
        for (MaterialInput input : industryRepository.loadMaterialInputs()) {
            materials.computeIfAbsent(input.blueprintID(), id -> new HashMap<>())
                    .computeIfAbsent(input.activityID(), id -> new ArrayList<>())
                    .add(input);
        }
        materials.replaceAll((blueprintID, activities) -> {
            activities.replaceAll((activityID, inputs) -> List.copyOf(inputs));
            return Map.copyOf(activities);
        });
        this.materialsForPrint = Map.copyOf(materials);

        Map<RigBonusKey, Set<Integer>> rigGroups = new HashMap<>();
        Map<Integer, Integer> metaGroups = new HashMap<>();
        for (RigEffect effect : industryRepository.loadRigEffects()) {
            RigBonusKey key = new RigBonusKey(effect.rigTypeID(), effect.activityID(), effect.bonusType());
            rigGroups.computeIfAbsent(key, ignored -> new HashSet<>()).add(effect.productGroupID());
            metaGroups.put(effect.rigTypeID(), effect.metaGroupID());
        }
        rigGroups.replaceAll((key, groups) -> Set.copyOf(groups));
        this.rigAffectedGroups = Map.copyOf(rigGroups);
        Set<RigBonusKey> scienceEffects = new HashSet<>();
        for (ScienceRigEffect effect : industryRepository.loadScienceRigEffects()) {
            scienceEffects.add(new RigBonusKey(effect.rigTypeID(), effect.activityID(), effect.bonusType()));
            metaGroups.put(effect.rigTypeID(), effect.metaGroupID());
        }
        this.scienceRigEffects = Set.copyOf(scienceEffects);
        this.rigMetaGroups = Map.copyOf(metaGroups);

        try (var input = new ClassPathResource("industry/adjusted_prices.json").getInputStream()) {
            Map<Integer, Double> prices = jsonMapper.readValue(input, new TypeReference<>() {});
            this.adjustedPrices = Map.copyOf(prices);
        }

        try (var input = new ClassPathResource("industry/system_indexes.json").getInputStream()) {
            Map<Integer, Map<Integer, Double>> indexes = jsonMapper.readValue(input, new TypeReference<>() {});
            indexes.replaceAll((systemID, activities) -> Map.copyOf(activities));
            this.systemIndexes = Map.copyOf(indexes);
        }
    }

    public Double getAdjustedPrice(int typeID) {
        return adjustedPrices.get(typeID);
    }

    public Double getSystemIndex(int systemID, int activityID) {
        return systemIndexes.getOrDefault(systemID, Map.of()).get(activityID);
    }

    public Set<Integer> getRigAffectedGroups(int rigTypeID, int activityID, String bonusType) {
        return rigAffectedGroups.getOrDefault(new RigBonusKey(rigTypeID, activityID, bonusType), Set.of());
    }

    public Integer getRigMetaGroupID(int rigTypeID) {
        return rigMetaGroups.get(rigTypeID);
    }

    public boolean hasScienceRigEffect(int rigTypeID, int activityID, String bonusType) {
        return scienceRigEffects.contains(new RigBonusKey(rigTypeID, activityID, bonusType));
    }

    // Returns null when the catalog has no recipe for the blueprint or product.
    public PrintMetadata getPrintMetadata(int blueprintID) {
        return blueprintIdToMetadata.get(blueprintID);
    }

    public PrintMetadata getPrintMetadataForProduct(int productID) {
        return productIdToMetadata.get(productID);
    }

    public List<MaterialInput> getMaterialInputs(int blueprintID, int activityID) {
        return materialsForPrint.getOrDefault(blueprintID, Map.of())
                .getOrDefault(activityID, List.of());
    }

    public int typeIDFromName(String name) {
        Integer typeID = nameToTypeId.get(name);
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown type name: " + name);
        }
        return typeID;
    }

    private record RigBonusKey(int rigTypeID, int activityID, String bonusType) {}
}
