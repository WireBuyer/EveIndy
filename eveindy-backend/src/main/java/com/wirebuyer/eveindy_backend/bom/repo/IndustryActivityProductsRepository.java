package com.wirebuyer.eveindy_backend.bom.repo;

import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityProduct;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class IndustryActivityProductsRepository {

    private static final String RECIPE_QUERY = """
            SELECT p.typeID, p.activityID, p.productTypeID, p.quantity,
                   blueprint.typeName AS blueprintName, product.typeName AS productName
            FROM industryActivityProducts p
            JOIN industryActivity a ON a.typeID = p.typeID AND a.activityID = p.activityID
            JOIN invTypes blueprint ON blueprint.typeID = p.typeID
            JOIN invTypes product ON product.typeID = p.productTypeID
            WHERE blueprint.published = 1 AND p.activityID IN (1, 11)
            """;

    private final JdbcClient jdbcClient;

    public IndustryActivityProductsRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<IndustryActivityProduct> findByBlueprintID(int typeID) {
        return jdbcClient.sql(RECIPE_QUERY + " AND p.typeID = :typeID")
                .param("typeID", typeID)
                .query(IndustryActivityProduct.class)
                .optional();
    }

    public Optional<IndustryActivityProduct> findByProductID(int productTypeID) {
        return jdbcClient.sql(RECIPE_QUERY + " AND p.productTypeID = :productTypeID")
                .param("productTypeID", productTypeID)
                .query(IndustryActivityProduct.class)
                .optional();
    }
}
