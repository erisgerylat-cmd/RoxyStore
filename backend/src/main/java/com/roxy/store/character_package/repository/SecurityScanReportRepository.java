package com.roxy.store.character_package.repository;

import com.roxy.store.character_package.domain.SecurityScanReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SecurityScanReportRepository extends JpaRepository<SecurityScanReport, Long> {

    Optional<SecurityScanReport> findByVersionId(Long versionId);

    boolean existsByVersionId(Long versionId);
}
