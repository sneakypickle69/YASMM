package com.daniel.utils.cache;

import com.daniel.utils.logger.AwesomeLogger;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class GenericCache<K, V> implements IGenericCache<K, V> {
    private static final Long DEFAULT_MAX_TIMEOUT = 60L;

    private final Map<K, CacheValue<V>> cacheMap = new ConcurrentHashMap<>();
    private final Long cacheTimeout;

    public GenericCache() {
        this(DEFAULT_MAX_TIMEOUT);
    }

    public GenericCache(Long cacheTimeout) {
        this.cacheTimeout = cacheTimeout;
    }

    @Override
    public void clean() {
        for (K key : getExpiredKeys()) {
            AwesomeLogger.info("Removing expired cache entry of %s".formatted(key));
            remove(key);
        }
    }

    private Set<K> getExpiredKeys() {
        return cacheMap.entrySet().stream()
                .filter(entry -> isExpired(entry.getValue()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private boolean isExpired(CacheValue<V> cacheValue) {
        LocalDateTime expirationDateTime = cacheValue.getCreatedAt().plusMinutes(cacheTimeout);
        return LocalDateTime.now().isAfter(expirationDateTime);
    }

    @Override
    public void clear() {
        cacheMap.clear();
        AwesomeLogger.info("Cleared cache");
    }

    @Override
    public boolean containsKey(K key) {
        return cacheMap.containsKey(key);
    }

    @Override
    public Optional<V> get(K key) {
        clean();
        Optional<V> cacheValue = Optional.ofNullable(cacheMap.get(key)).map(CacheValue::getValue);
        cacheValue.ifPresent(_ -> AwesomeLogger.info("Got items of %s from cache".formatted(key)));
        return cacheValue;
    }

    @Override
    public void put(K key, V value) {
        cacheMap.put(key, createCacheValue(value));
        AwesomeLogger.info("Put value of %s in cache".formatted(key));
    }

    private CacheValue<V> createCacheValue(V value) {
        LocalDateTime now = LocalDateTime.now();
        return new CacheValue<V>() {
            @Override
            public V getValue() {
                return value;
            }

            @Override
            public LocalDateTime getCreatedAt() {
                return now;
            }
        };
    }

    @Override
    public void remove(K key) {
        cacheMap.remove(key);
        AwesomeLogger.info("Removed %s from cache.".formatted(key));
    }

    private interface CacheValue<V> {
        V getValue();

        LocalDateTime getCreatedAt();
    }
}
