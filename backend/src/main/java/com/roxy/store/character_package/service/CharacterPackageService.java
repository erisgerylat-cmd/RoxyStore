package com.roxy.store.character_package.service;

import com.roxy.store.character_package.domain.CharacterPackage;
import com.roxy.store.character_package.dto.PackageListItem;
import com.roxy.store.character_package.repository.CharacterPackageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CharacterPackageService {

    private final CharacterPackageRepository packageRepository;

    @Transactional(readOnly = true)
    public Page<PackageListItem> listPackages(int page, int size, String sortBy) {
        Sort sort = Sort.by(Sort.Direction.DESC, sortBy != null ? sortBy : "totalDownloads");
        Pageable pageable = PageRequest.of(page, size, sort);

        return packageRepository.findAll(pageable)
                .map(this::convertToListItem);
    }

    @Transactional(readOnly = true)
    public Page<PackageListItem> searchPackages(String query, int page, int size, String sortBy) {
        Sort sort = Sort.by(Sort.Direction.DESC, sortBy != null ? sortBy : "totalDownloads");
        Pageable pageable = PageRequest.of(page, size, sort);

        return packageRepository.searchByQuery(query, pageable)
                .map(this::convertToListItem);
    }

    @Transactional(readOnly = true)
    public Optional<CharacterPackage> findByName(String name) {
        return packageRepository.findByName(name);
    }

    @Transactional(readOnly = true)
    public Optional<CharacterPackage> findById(Long id) {
        return packageRepository.findById(id);
    }

    @Transactional
    public CharacterPackage save(CharacterPackage pkg) {
        return packageRepository.save(pkg);
    }

    private PackageListItem convertToListItem(CharacterPackage pkg) {
        PackageListItem item = new PackageListItem();
        item.setId(pkg.getId());
        item.setName(pkg.getName());
        item.setDisplayName(pkg.getDisplayName());
        item.setDescription(pkg.getDescription());
        item.setAuthorName(pkg.getAuthorName());
        item.setTotalDownloads(pkg.getTotalDownloads());
        item.setFavoriteCount(pkg.getFavoriteCount());
        item.setRatingAvg(pkg.getRatingAvg() != null ? pkg.getRatingAvg().toString() : "0.00");
        item.setRatingCount(pkg.getRatingCount());
        item.setIsOfficial(pkg.getIsOfficial());
        item.setKeywords(pkg.getKeywords());
        item.setCategories(pkg.getCategories());
        item.setCreatedAt(pkg.getCreatedAt());
        item.setUpdatedAt(pkg.getUpdatedAt());
        return item;
    }
}
