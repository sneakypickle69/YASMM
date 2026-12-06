package com.daniel.utils.cache;

import com.daniel.utils.logger.AwesomeLogger;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class GenericCache<K, V> implements IGenericCache<K, V> {
    private static final Long DEFAULT_MAX_TIMEOUT = 60L;

    private Map<K, CacheValue<V>> cacheMap;
    private final Long cacheTimeout;

    public GenericCache() {
        this(DEFAULT_MAX_TIMEOUT);
    }

    public GenericCache(Long cacheTimeout) {
        this.cacheTimeout = cacheTimeout;
        this.clear();
    }

    @Override
    public void clean() {
        for (K key : getExpiredKeys()) {
            remove(key);
        }
    }

    private Set<K> getExpiredKeys() {
        return cacheMap.keySet().parallelStream()
                .filter(this::isExpired)
                .collect(Collectors.toSet());
    }

    private boolean isExpired(K key) {
        LocalDateTime expirationDateTime = cacheMap.get(key).getCreatedAt().plusMinutes(cacheTimeout);
        return LocalDateTime.now().isAfter(expirationDateTime);
    }

    @Override
    public void clear() {
        cacheMap = new HashMap<>();
    }

    @Override
    public boolean containsKey(K key) {
        return cacheMap.containsKey(key);
    }

    @Override
    public Optional<V> get(K key) {
        clean();
        Optional<V> cacheValue = Optional.ofNullable(cacheMap.get(key)).map(CacheValue::getValue);
        if (cacheValue.isPresent()) {
            AwesomeLogger.info("Got items of " + key + " from cache");
        }
        return Optional.ofNullable(cacheMap.get(key)).map(CacheValue::getValue);
    }

    @Override
    public void put(K key, V value) {
        cacheMap.put(key, createCacheValue(value));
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
    }

    private interface CacheValue<V> {
        V getValue();

        LocalDateTime getCreatedAt();
    }
}
