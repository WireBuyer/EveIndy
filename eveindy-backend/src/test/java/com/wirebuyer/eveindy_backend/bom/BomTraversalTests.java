package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.repo.IndustryRepository;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BomTraversalTests {
    private static IndustryCatalog catalog;
    private static BomTraversal traversal;

    @BeforeAll
    static void loadReferenceData() {
        var repository = new IndustryRepository(
                new DriverManagerDataSource("jdbc:sqlite:file:../sde/eve.db?mode=ro"));
        catalog = new IndustryCatalog(repository);
        traversal = new BomTraversal(catalog);
    }

    @Test
    void emptyBoughtSetMatchesFullTraversal() {
        List<RootPrintEntity> roots = List.of(root("Hammerhead II Blueprint"));

        assertThat(traversal.getDepths(roots, Set.of()))
                .isEqualTo(traversal.validateAndGetDepths(roots));
    }

    @Test
    void buyingEveryDirectChildPrintLeavesOnlyTheFirstLayer() {
        RootPrintEntity root = root("Hammerhead II Blueprint");
        List<RootPrintEntity> roots = List.of(root);
        PrintMetadata rootMetadata = catalog.getPrintMetadata(root.getBlueprintID());

        Set<Integer> bought = new HashSet<>();
        for (MaterialInput input : catalog.getMaterialInputs(rootMetadata.blueprintID(), rootMetadata.activity())) {
            PrintMetadata child = catalog.getPrintMetadataForProduct(input.materialTypeID());
            if (child != null) {
                bought.add(child.blueprintID());
            }
        }

        Map<Integer, Integer> full = traversal.validateAndGetDepths(roots);
        Map<Integer, Integer> pruned = traversal.getDepths(roots, bought);

        assertThat(bought).isNotEmpty();
        assertThat(full.values()).anyMatch(depth -> depth > 1);
        assertThat(pruned.values()).containsOnly(1);
        assertThat(full.keySet()).containsAll(pruned.keySet());
    }

    private static RootPrintEntity root(String blueprintName) {
        RootPrintEntity root = new RootPrintEntity();
        root.setBlueprintID(catalog.nameToTypeID(blueprintName));
        return root;
    }
}
