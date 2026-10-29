package com.wirebuyer.eveindy_backend.industry.repo;

import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.util.List;

@Repository
public class IndustryRepository {
    private final JdbcClient jdbcClient;

    public IndustryRepository(@Qualifier("sde") DataSource dataSource) {
        this.jdbcClient = JdbcClient.create(dataSource);
    }

    public List<PrintMetadata> loadPrintMetadata() {
        return jdbcClient.sql("""
                SELECT p.typeID AS blueprintID,
                       p.productTypeID AS productID,
                       p.activityID,
                       bp.typeName AS blueprintName,
                       prod.typeName AS productName,
                       p.quantity AS outputPerRun,
                       a.time AS activityTime
                FROM industryActivityProducts p
                JOIN industryActivity a ON a.typeID = p.typeID AND a.activityID = p.activityID
                JOIN invTypes bp ON bp.typeID = p.typeID
                JOIN invTypes prod ON prod.typeID = p.productTypeID
                WHERE p.activityID IN (1, 11)
                  AND bp.published = 1
                  AND prod.published = 1
                """).query(PrintMetadata.class).list();
    }

    public List<MaterialInput> loadMaterialInputs() {
        return jdbcClient.sql("""
                SELECT m.typeID AS blueprintID,
                       m.activityID,
                       m.materialTypeID,
                       mat.typeName AS materialName,
                       mat.groupID,
                       m.quantity AS baseQuantity
                FROM industryActivityMaterials m
                JOIN invTypes bp ON bp.typeID = m.typeID
                JOIN invTypes mat ON mat.typeID = m.materialTypeID
                WHERE m.activityID IN (1, 11)
                  AND bp.published = 1
                  AND mat.published = 1
                """).query(MaterialInput.class).list();
    }
}
