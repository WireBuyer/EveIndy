package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;

public record BomNode(PrintMetadata metadata, ProductionPrint productionPrint) {}
