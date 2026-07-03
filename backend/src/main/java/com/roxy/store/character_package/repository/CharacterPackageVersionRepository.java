package com.roxy.store.character_package.repository;

import com.roxy.store.character_package.domain.CharacterPackageVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CharacterPackageVersionRepository extends JpaRepository<CharacterPackageVersion, Long> {

    Optional<CharacterPackageVersion> findByPackageIdAndVersion(Long packageId, String version);

    boolean existsByPackageIdAndVersion(Long packageId, String version);

    boolean existsByFileSha256(String fileSha256);

    Page<CharacterPackageVersion> findByPackageId(Long packageId, Pageable pageable);

    Page<CharacterPackageVersion> findByStatus(CharacterPackageVersion.VersionStatus status, Pageable pageable);
}
