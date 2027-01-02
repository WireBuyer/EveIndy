package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;

import java.util.UUID;

// a saved structure used for one blueprint instead of the plan's default
public record StructureOverride(UUID structureID, StructureConfig config) {}
