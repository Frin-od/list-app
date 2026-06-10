package com.example.crm.config;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.benmanes.caffeine.cache.Caffeine;

/**
 * 缓存配置类
 * <p>
 * 使用 Caffeine 作为本地缓存提供者，支持 SOP 步骤模板等小数据集的高效缓存。
 * </p>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /** SOP 步骤模板缓存名称 */
    public static final String CACHE_SOP_STEP_TEMPLATE = "sopStepTemplate";

    /**
     * 配置 Spring Cache 管理器
     * <p>
     * 注意：Spring 默认的 ConcurrentMapCacheManager 不支持过期时间，
     * Caffeine 缓存的过期由 CAFFEINE_CACHE 提供，@Cacheable 使用默认 ConcurrentMap 实现。
     * 如需严格过期控制，可使用 spring-context-support 中的 CaffeineCacheManager。
     * </p>
     */
    @Bean
    public CacheManager cacheManager() {
        ConcurrentMapCacheManager manager = new ConcurrentMapCacheManager();
        manager.setCacheNames(Collections.singletonList(CACHE_SOP_STEP_TEMPLATE));
        return manager;
    }

    /**
     * Caffeine 缓存实例（支持过期和统计）
     * <p>
     * 可直接注入使用，如：
     * {@code
     * @Autowired
     * private Cache<Object, Object> caffeineCache;
     * }
     */
    @Bean
    public com.github.benmanes.caffeine.cache.Cache<Object, Object> caffeineCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(1, TimeUnit.HOURS)
                .maximumSize(64)
                .recordStats()
                .build();
    }
}
