package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.EffectKey;
import com.wirebuyer.eveindy_backend.industry.domain.IndustryEffect;
import com.wirebuyer.eveindy_backend.industry.domain.Security;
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
    private final Map<Integer, Map<Activity, List<MaterialInput>>> materialsForPrint;
    private final Map<Integer, Double> adjustedPrices;
    private final Map<Integer, Map<Activity, Double>> systemIndexes;
    private final Map<Integer, Security> systemSecurity;
    private final Map<String, Integer> systemNameToId;
    private final Map<Integer, String> systemNames;
    private final Map<EffectKey, IndustryEffect> industryEffects;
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

        Map<Integer, Map<Activity, List<MaterialInput>>> materials = new HashMap<>();
        for (MaterialInput input : industryRepository.loadMaterialInputs()) {
            materials.computeIfAbsent(input.blueprintID(), id -> new EnumMap<>(Activity.class))
                    .computeIfAbsent(input.activity(), activity -> new ArrayList<>())
                    .add(input);
        }
        materials.replaceAll((blueprintID, activities) -> {
            activities.replaceAll((activity, inputs) -> List.copyOf(inputs));
            return Map.copyOf(activities);
        });
        this.materialsForPrint = Map.copyOf(materials);

        this.industryEffects = industryRepository.loadIndustryEffects();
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
            Map<Integer, Map<Activity, Double>> indexes = jsonMapper.readValue(input, new TypeReference<>() {});
            indexes.replaceAll((systemID, activities) -> Map.copyOf(activities));
            this.systemIndexes = Map.copyOf(indexes);
        }
    }

    public double getAdjustedPrice(int typeID) {
        return adjustedPrices.getOrDefault(typeID, 0.0);
    }

    public Double getSystemIndex(int systemID, Activity activity) {
        return systemIndexes.getOrDefault(systemID, Map.of()).get(activity);
    }

    public Security getSystemSecurity(int systemID) {
        Security security = systemSecurity.get(systemID);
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

    /** Returns the security-adjusted fractional reduction, or zero when no bonus applies. */
    public double getBonus(int sourceTypeID, Activity activity, BonusType bonusType,
                           int productGroupID, int productCategoryID, Security security) {
        var key = new EffectKey(sourceTypeID, activity, bonusType);
        IndustryEffect effect = industryEffects.get(key);
        if (effect == null) {
            return 0.0;
        }
        Double bonus = effect.groupBonuses().get(productGroupID);
        if (bonus == null) {
            bonus = effect.categoryBonuses().get(productCategoryID);
        }
        double factor = switch (security) {
            case HIGHSEC -> effect.highsecFactor();
            case LOWSEC -> effect.lowsecFactor();
            case NULLSEC, WORMHOLE -> effect.nullsecFactor();
        };
        return (bonus != null ? bonus : effect.defaultBonus()) * factor;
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

    // Returns null when the catalog has no recipe for the blueprint or product.
    public PrintMetadata getPrintMetadata(int blueprintID) {
        return blueprintIdToMetadata.get(blueprintID);
    }

    public PrintMetadata getPrintMetadataForProduct(int productID) {
        return productIdToMetadata.get(productID);
    }

    public List<MaterialInput> getMaterialInputs(int blueprintID, Activity activity) {
        return materialsForPrint.getOrDefault(blueprintID, Map.of())
                .getOrDefault(activity, List.of());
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

}
