package com.shopflow.backend.service;

import com.shopflow.backend.dto.CategoryDto;
import com.shopflow.backend.dto.CategoryRequest;
import com.shopflow.backend.entity.Category;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CatalogMapper;
import com.shopflow.backend.repository.CategoryRepository;
import com.shopflow.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CatalogMapper mapper;

    /** Arbre complet : categories racines avec leurs sous-categories. */
    public List<CategoryDto> tree() {
        return categoryRepository.findByParentIsNullOrderByNameAsc().stream()
                .map(c -> mapper.toCategory(c, true)).toList();
    }

    /** Liste a plat (pratique pour les listes deroulantes). */
    public List<CategoryDto> flat() {
        return categoryRepository.findAll(Sort.by("name")).stream().map(c -> mapper.toCategory(c, false)).toList();
    }

    public CategoryDto get(Long id) {
        return mapper.toCategory(find(id), true);
    }

    /** La categorie et toutes ses descendantes : filtrer sur "Bottes" inclut aussi "Chelsea boots". */
    public Set<Long> descendantIds(Long id) {
        Set<Long> ids = new HashSet<>();
        collect(find(id), ids);
        return ids;
    }

    @Transactional
    public CategoryDto create(CategoryRequest req) {
        String name = req.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Une catégorie porte déjà ce nom");
        }
        Category c = new Category(name, req.getDescription());
        if (req.getParentId() != null) {
            c.setParent(find(req.getParentId()));
        }
        return mapper.toCategory(categoryRepository.save(c), false);
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest req) {
        Category c = find(id);
        String name = req.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Une catégorie porte déjà ce nom");
        }
        Category newParent = req.getParentId() == null ? null : find(req.getParentId());
        // Interdit de creer une boucle : le nouveau parent ne doit pas etre la categorie ou l'un de ses descendants.
        for (Category p = newParent; p != null; p = p.getParent()) {
            if (p.getId().equals(id)) {
                throw new BusinessException("Une catégorie ne peut pas être son propre parent");
            }
        }
        c.setName(name);
        c.setDescription(req.getDescription());
        c.setParent(newParent);
        return mapper.toCategory(c, false);
    }

    @Transactional
    public void delete(Long id) {
        Category c = find(id);
        if (categoryRepository.existsByParentId(id)) {
            throw new BusinessException("Supprimez d'abord les sous-catégories de « " + c.getName() + " »");
        }
        if (productRepository.existsByCategoriesId(id)) {
            throw new BusinessException("Cette catégorie contient encore des produits");
        }
        categoryRepository.delete(c);
    }

    private void collect(Category c, Set<Long> ids) {
        ids.add(c.getId());
        c.getSubCategories().forEach(sub -> collect(sub, ids));
    }

    private Category find(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
    }
}
