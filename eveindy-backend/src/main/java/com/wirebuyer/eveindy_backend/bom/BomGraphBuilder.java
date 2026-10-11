package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.entity.InvType;
import com.wirebuyer.eveindy_backend.bom.model.BomGraph;
import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityMaterial;
import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityProduct;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryActivityMaterialsRepository;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryActivityProductsRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class BomGraphBuilder {

    private final IndustryActivityMaterialsRepository materialsRepository;
    private final IndustryActivityProductsRepository productsRepository;

    public BomGraphBuilder(IndustryActivityMaterialsRepository materialsRepository,
                           IndustryActivityProductsRepository productsRepository) {
        this.materialsRepository = materialsRepository;
        this.productsRepository = productsRepository;
    }

    /** Build a fresh graph for this selection; no discovery data is shared between calculations. */
    public BomGraph build(List<InvType> blueprints) {
        BomGraph graph = new BomGraph();
        // Load all roots first so discovery uses each root's selected blueprint recipe.
        for (InvType blueprint : blueprints) {
            IndustryActivityProduct recipe = productsRepository.findByBlueprintID(blueprint.getTypeID())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No published production recipe for " + blueprint.getTypeName()));
            registerRecipe(recipe, graph);
            graph.rootIDs().add(recipe.productTypeID());
        }

        for (int rootID : graph.rootIDs()) {
            discoverDependencies(rootID, graph);
        }
        assignDepths(graph);
        return graph;
    }

    /** Roots and discovered buildable components use the same print configuration model. */
    private void registerRecipe(IndustryActivityProduct recipe, BomGraph graph) {
        if (recipe.quantity() < 1) {
            throw new IllegalArgumentException("Recipe output must be positive: " + recipe.blueprintName());
        }
        graph.recipes().put(recipe.productTypeID(), recipe);
        graph.prints().put(recipe.productTypeID(), new ProductionPrint(recipe.typeID()));
        graph.names().put(recipe.productTypeID(), recipe.productName());
    }

    private void discoverDependencies(int productID, BomGraph graph) {
        if (graph.inputs().containsKey(productID)) {
            return;
        }
        // An input entry marks this product as visited. Add it before descending so shared
        // components and cycles cannot cause repeated expansion; cycles are rejected later.
        graph.inputs().put(productID, List.of());

        // Roots already have recipes; other components are looked up by the product they produce.
        IndustryActivityProduct recipe = graph.recipes().get(productID);
        if (recipe == null) {
            Optional<IndustryActivityProduct> found = productsRepository.findByProductID(productID);
            if (found.isEmpty()) {
                // No eligible recipe: this is a terminal material. The empty entry caches the miss.
                return;
            }
            recipe = found.get();
            registerRecipe(recipe, graph);
        }

        List<IndustryActivityMaterial> inputs = materialsRepository.findMaterials(recipe.typeID(), recipe.activityID());
        graph.inputs().put(productID, inputs);
        for (IndustryActivityMaterial material : inputs) {
            graph.names().put(material.materialTypeID(), material.materialName());
            discoverDependencies(material.materialTypeID(), graph);
        }
    }

    /** Assign each product its longest distance from any root, waiting for all parents first. */
    private void assignDepths(BomGraph graph) {
        Map<Integer, Integer> remainingParents = new HashMap<>();
        for (int productID : graph.inputs().keySet()) {
            remainingParents.put(productID, 0);
            graph.depths().put(productID, 0);
        }
        // Count incoming dependencies so a product becomes ready only after all its parents.
        for (List<IndustryActivityMaterial> inputs : graph.inputs().values()) {
            for (IndustryActivityMaterial material : inputs) {
                remainingParents.merge(material.materialTypeID(), 1, Integer::sum);
            }
        }

        ArrayDeque<Integer> ready = new ArrayDeque<>();
        remainingParents.forEach((productID, parents) -> {
            if (parents == 0) {
                ready.add(productID);
            }
        });

        int processed = 0;
        while (!ready.isEmpty()) {
            int productID = ready.remove();
            processed++;
            int childDepth = graph.depths().get(productID) + 1;
            for (IndustryActivityMaterial material : graph.inputs().get(productID)) {
                int childID = material.materialTypeID();
                // Shared components keep the deepest path, regardless of which parent is visited first.
                graph.depths().merge(childID, childDepth, Integer::max);
                if (remainingParents.merge(childID, -1, Integer::sum) == 0) {
                    ready.add(childID);
                }
            }
        }

        // Products left unprocessed are blocked by a cycle in their dependencies.
        if (processed != graph.inputs().size()) {
            throw new IllegalArgumentException("Production recipes contain a dependency cycle");
        }
        // A root with positive depth is also a dependency of another selected root.
        for (int rootID : graph.rootIDs()) {
            if (graph.depths().get(rootID) > 0) {
                throw new IllegalArgumentException(
                        graph.names().get(rootID) + " cannot be selected because another root requires it");
            }
        }
    }
}
