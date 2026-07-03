package com.roxy.store.character_package.repository;

import com.roxy.store.character_package.domain.CharacterPackage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CharacterPackageRepository extends JpaRepository<CharacterPackage, Long> {

    Optional<CharacterPackage> findByName(String name);

    boolean existsByName(String name);

    Page<CharacterPackage> findByOwnerId(Long ownerId, Pageable pageable);

    Page<CharacterPackage> findByIsOfficial(Boolean isOfficial, Pageable pageable);

    /**
     * 按关键词搜索（名称、显示名称、描述、作者）
     */
    @Query("""
        SELECT p FROM CharacterPackage p
        WHERE (:query IS NULL OR :query = ''
            OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(p.displayName) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(p.authorName) LIKE LOWER(CONCAT('%', :query, '%')))
        """)
    Page<CharacterPackage> searchByQuery(@Param("query") String query, Pageable pageable);
}
