package com.omar.ecommercemvc.service;

import com.omar.ecommercemvc.dao.CartDAO;
import com.omar.ecommercemvc.dao.ProductDAO;
import com.omar.ecommercemvc.model.CartItem;
import com.omar.ecommercemvc.util.CacheConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class CartService {

    private static final Logger logger = LoggerFactory.getLogger(CartService.class);

    private final CartDAO cartDAO = new CartDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final CacheService cacheService = new CacheService();

    public List<CartItem> getCartByUserId(Long userId) {
        logger.info("Fetching cart for user id: {}", userId);
        String cacheKey = CacheConstants.CART_CACHE_PREFIX + userId;
        List<CartItem> cached = cacheService.getList(cacheKey, CartItem.class);
        if (cached != null) {
            return cached;
        }
        List<CartItem> items = cartDAO.findByUserId(userId);
        cacheService.set(cacheKey, items);
        return items;
    }

    public boolean addToCart(Long userId, Long productId, int quantity) {
        logger.info("Adding product {} to cart for user {} (qty: {})", productId, userId, quantity);

        if (productDAO.findById(productId) == null) {
            logger.warn("Product not found: {}", productId);
            return false;
        }

        CartItem existing = cartDAO.findByUserAndProduct(userId, productId);
        if (existing != null) {
            int newQuantity = existing.getQuantity() + quantity;
            boolean updated = cartDAO.updateQuantity(existing.getId(), newQuantity);
            if (updated) {
                cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
            }
            return updated;
        }

        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setProductId(productId);
        item.setQuantity(quantity);
        cartDAO.save(item);
        cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
        return true;
    }

    public boolean updateCartItemQuantity(Long cartItemId, Long userId, int quantity) {
        logger.info("Updating cart item {} quantity to {}", cartItemId, quantity);
        boolean updated = cartDAO.updateQuantity(cartItemId, quantity);
        if (updated) {
            cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
        }
        return updated;
    }

    public boolean removeFromCart(Long cartItemId, Long userId) {
        logger.info("Removing cart item {}", cartItemId);
        boolean deleted = cartDAO.deleteById(cartItemId);
        if (deleted) {
            cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
        }
        return deleted;
    }

    public boolean clearCart(Long userId) {
        boolean deleted = cartDAO.deleteByUserId(userId);
        if (deleted) {
            cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
        }
        return deleted;
    }
}
