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
    // TODO: move stuff like static and dynamic data (api results) into different files
    
    // TODO: implement fortizar variants later
    private static final Map<Integer, String> STRUCTURE_NAMES = Map.ofEntries(
            Map.entry(0, "Station"),
            Map.entry(35825, "Raitaru"),
            Map.entry(35826, "Azbel"),
            Map.entry(35827, "Sotiyo"),
            Map.entry(35832, "Astrahus"),
            Map.entry(35833, "Fortizar"),
            Map.entry(35834, "Keepstar"),
            Map.entry(35835, "Athanor"),
            Map.entry(35836, "Tatara")
    );

    private final Map<String, Integer> nameToTypeId;
    private final Map<String, Integer> structureNameToTypeId;
    private final Map<Integer, PrintMetadata> blueprintIdToMetadata;
    private final Map<Integer, PrintMetadata> productIdToMetadata;
    private final Map<Integer, Map<Integer, List<MaterialInput>>> materialsForPrint;
    private final Map<Integer, Double> adjustedPrices;
    private final Map<Integer, Map<Integer, Double>> systemIndexes;
    private final Map<Integer, String> systemSecurity;
    private final Map<String, Integer> systemNameToId;
    private final Map<Integer, String> systemNames;
    private final Map<RigBonusKey, Set<Integer>> rigAffectedGroups;
    private final Set<RigBonusKey> scienceRigEffects;
    private final Map<Integer, Integer> rigMetaGroups;
    private final Map<Integer, String> rigNames;
    private final Map<String, Integer> rigNameToTypeId;

    public IndustryCatalog(IndustryRepository industryRepository, JsonMapper jsonMapper) throws IOException {
        Map<String, Integer> typeIDs = new HashMap<>();
        Map<Integer, PrintMetadata> printMetadata = new LinkedHashMap<>();
        for (PrintMetadata metadata : industryRepository.loadPrintMetadata()) {
            typeIDs.put(metadata.blueprintName().strip().toLowerCase(Locale.ROOT), metadata.blueprintID());
            typeIDs.put(metadata.productName().strip().toLowerCase(Locale.ROOT), metadata.productID());
            printMetadata.put(metadata.blueprintID(), metadata);
        }
        this.nameToTypeId = Map.copyOf(typeIDs);
        this.blueprintIdToMetadata = Collections.unmodifiableMap(printMetadata);

        Map<String, Integer> structureIDs = new HashMap<>();
        STRUCTURE_NAMES.forEach((id, name) ->
                structureIDs.put(name.strip().toLowerCase(Locale.ROOT), id));
        this.structureNameToTypeId = Map.copyOf(structureIDs);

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
        this.rigNames = Map.copyOf(industryRepository.loadRigNames());
        Map<String, Integer> rigIDs = new HashMap<>();
        rigNames.forEach((id, name) ->
                rigIDs.put(name.strip().toLowerCase(Locale.ROOT), id));
        this.rigNameToTypeId = Map.copyOf(rigIDs);
        this.systemSecurity = Map.copyOf(industryRepository.loadSystemSecurity());
        Map<String, Integer> systemIDs = new HashMap<>();
        Map<Integer, String> systemNames = new HashMap<>();
        industryRepository.loadSystemIDsByName().forEach((name, id) -> {
            systemIDs.put(name.strip().toLowerCase(Locale.ROOT), id);
            systemNames.put(id, name);
        });
        this.systemNameToId = Map.copyOf(systemIDs);
        this.systemNames = Map.copyOf(systemNames);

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

    public double getAdjustedPrice(int typeID) {
        return adjustedPrices.getOrDefault(typeID, 0.0);
    }

    public Double getSystemIndex(int systemID, int activityID) {
        return systemIndexes.getOrDefault(systemID, Map.of()).get(activityID);
    }

    public String getSystemSecurity(int systemID) {
        String security = systemSecurity.get(systemID);
        if (security == null) {
            throw new IllegalArgumentException("Unknown solar system ID: " + systemID);
        }
        return security;
    }

    public int systemIDFromName(String name) {
        Integer systemID = systemNameToId.get(name.strip().toLowerCase(Locale.ROOT));
        if (systemID == null) {
            throw new IllegalArgumentException("Unknown solar system name: " + name);
        }
        return systemID;
    }

    public String getSystemName(int systemID) {
        String name = systemNames.get(systemID);
        if (name == null) {
            throw new IllegalArgumentException("Unknown solar system ID: " + systemID);
        }
        return name;
    }

    public Set<Integer> getRigAffectedGroups(int rigTypeID, int activityID, String bonusType) {
        return rigAffectedGroups.getOrDefault(new RigBonusKey(rigTypeID, activityID, bonusType), Set.of());
    }

    public String getRigName(int rigTypeID) {
        String rigName = rigNames.get(rigTypeID);
        if (rigName == null) {
            throw new IllegalArgumentException("Unknown rig type ID: " + rigTypeID);
        }
        return rigName;
    }

    public int rigNameToTypeID(String name) {
        Integer rigTypeID = rigNameToTypeId.get(name.strip().toLowerCase(Locale.ROOT));
        if (rigTypeID == null) {
            throw new IllegalArgumentException("Unknown rig name: " + name);
        }
        return rigTypeID;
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

    public int nameToTypeID(String name) {
        Integer typeID = nameToTypeId.get(name.strip().toLowerCase(Locale.ROOT));
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown type name: " + name);
        }
        return typeID;
    }

    public int structureNameToTypeID(String name) {
        Integer typeID = structureNameToTypeId.get(name.strip().toLowerCase(Locale.ROOT));
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown structure name: " + name);
        }
        return typeID;
    }

    public String getStructureName(int typeID) {
        String name = STRUCTURE_NAMES.get(typeID);
        if (name == null) {
            throw new IllegalArgumentException("Unknown structure type ID: " + typeID);
        }
        return name;
    }

    private record RigBonusKey(int rigTypeID, int activityID, String bonusType) {}
}
