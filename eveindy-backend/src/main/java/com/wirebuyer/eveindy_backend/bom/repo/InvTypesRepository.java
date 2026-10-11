package com.wirebuyer.eveindy_backend.bom.repo;

import com.wirebuyer.eveindy_backend.bom.entity.InvType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvTypesRepository extends JpaRepository<InvType, Integer> {

    List<InvType> findByTypeNameIn(List<String> names);
}
