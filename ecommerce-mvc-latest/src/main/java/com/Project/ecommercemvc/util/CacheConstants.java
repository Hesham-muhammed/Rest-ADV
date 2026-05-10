package com.omar.ecommercemvc.util;

public class CacheConstants {

    public static final String PRODUCTS_CACHE_KEY = "products:all";
    public static final String PRODUCT_CACHE_PREFIX = "product:";

    public static final String CATEGORIES_CACHE_KEY = "categories:all";
    public static final String CATEGORY_CACHE_PREFIX = "category:";

    public static final String CART_CACHE_PREFIX = "cart:user:";
    public static final String ORDERS_CACHE_PREFIX = "orders:user:";

    private CacheConstants() {
    }
}
