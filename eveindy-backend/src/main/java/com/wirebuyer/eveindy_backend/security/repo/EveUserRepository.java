package com.wirebuyer.eveindy_backend.security.repo;

import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EveUserRepository extends JpaRepository<EveUser, Long> {

    Optional<EveUser> findByEveIdAndCharacterOwnerHash(long eveId, String characterOwnerHash);
}
