package com.omar.ecommercemvc.service;

import com.omar.ecommercemvc.dao.CategoryDAO;
import com.omar.ecommercemvc.model.Category;
import com.omar.ecommercemvc.util.CacheConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class CategoryService {

    private static final Logger logger = LoggerFactory.getLogger(CategoryService.class);

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final CacheService cacheService = new CacheService();

    public List<Category> getAllCategories() {
        logger.info("Fetching all categories");
        List<Category> cached = cacheService.getList(CacheConstants.CATEGORIES_CACHE_KEY, Category.class);
        if (cached != null) {
            return cached;
        }
        List<Category> categories = categoryDAO.findAll();
        cacheService.set(CacheConstants.CATEGORIES_CACHE_KEY, categories);
        return categories;
    }

    public Category getCategoryById(Long id) {
        logger.info("Fetching category with id: {}", id);
        Category cached = cacheService.get(CacheConstants.CATEGORY_CACHE_PREFIX + id, Category.class);
        if (cached != null) {
            return cached;
        }
        Category category = categoryDAO.findById(id);
        if (category != null) {
            cacheService.set(CacheConstants.CATEGORY_CACHE_PREFIX + id, category);
        }
        return category;
    }

    public boolean addCategory(Category category) {
        logger.info("Adding new category: {}", category.getName());
        categoryDAO.save(category);
        cacheService.delete(CacheConstants.CATEGORIES_CACHE_KEY);
        return true;
    }

    public boolean updateCategory(Category category) {
        logger.info("Updating category with id: {}", category.getId());
        boolean updated = categoryDAO.update(category);
        if (updated) {
            cacheService.delete(CacheConstants.CATEGORY_CACHE_PREFIX + category.getId());
            cacheService.delete(CacheConstants.CATEGORIES_CACHE_KEY);
        }
        return updated;
    }

    public boolean deleteCategory(Long id) {
        boolean deleted = categoryDAO.deleteById(id);
        if (deleted) {
            cacheService.delete(CacheConstants.CATEGORY_CACHE_PREFIX + id);
            cacheService.delete(CacheConstants.CATEGORIES_CACHE_KEY);
        }
        return deleted;
    }
}
