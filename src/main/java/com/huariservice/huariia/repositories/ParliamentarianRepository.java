package com.huariservice.huariia.repositories;

import com.huariservice.huariia.entities.Parliamentarian;
import com.huariservice.huariia.entities.enums.ParliamentarianChamber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParliamentarianRepository extends JpaRepository<Parliamentarian, Long> {

    List<Parliamentarian> findByChamber(ParliamentarianChamber chamber);

    Page<Parliamentarian> findByChamber(ParliamentarianChamber chamber, Pageable pageable);

    @Query("""
            SELECT p FROM Parliamentarian p
            WHERE (:chamber IS NULL OR p.chamber = :chamber)
              AND (:state IS NULL OR UPPER(p.state) = UPPER(:state))
              AND (:party IS NULL OR UPPER(p.party) = UPPER(:party))
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.party) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Parliamentarian> findWithFilters(
            @Param("chamber") ParliamentarianChamber chamber,
            @Param("state") String state,
            @Param("party") String party,
            @Param("search") String search,
            Pageable pageable);

    List<Parliamentarian> findByPartyIgnoreCase(String party);

    Optional<Parliamentarian> findByExternalIdAndChamber(String externalId, ParliamentarianChamber chamber);

    long countByChamber(ParliamentarianChamber chamber);
}

