package com.wirebuyer.eveindy_backend.bom.repo;

import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityMaterial;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class IndustryActivityMaterialsRepository {

    private final JdbcClient jdbcClient;

    public IndustryActivityMaterialsRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<IndustryActivityMaterial> findMaterials(int typeID, int activityID) {
        return jdbcClient.sql("""
                SELECT m.typeID, m.activityID, m.materialTypeID, m.quantity,
                       material.typeName AS materialName
                FROM industryActivityMaterials m
                JOIN invTypes material ON material.typeID = m.materialTypeID
                WHERE m.typeID = :typeID AND m.activityID = :activityID
                """)
                .param("typeID", typeID)
                .param("activityID", activityID)
                .query(IndustryActivityMaterial.class)
                .list();
    }
}
