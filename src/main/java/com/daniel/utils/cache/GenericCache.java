package com.daniel.utils.cache;

import com.daniel.utils.logger.AwesomeLogger;
import com.vaadin.flow.server.VaadinSession;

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
            AwesomeLogger.info("Removing expired cache entry of %s".formatted(key));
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
        AwesomeLogger.info("Cleared cache");
    }

    @Override
    public boolean containsKey(K key) {
        return cacheMap.containsKey(key);
    }

    @Override
    @SuppressWarnings({"unchecked", "OptionalAssignedToNull"})
    public Optional<V> get(K key) {
        clean();
        VaadinSession session = VaadinSession.getCurrent();
        Optional<V> cacheValue = (Optional<V>) session.getAttribute(String.valueOf(key));

        if (cacheValue == null) {
            cacheValue = Optional.empty();
        }

        if (cacheValue.isEmpty()) {
            cacheValue = Optional.ofNullable(cacheMap.get(key)).map(CacheValue::getValue);
            session.setAttribute(String.valueOf(key), cacheValue);
        }

        if (cacheValue.isPresent()) {
            AwesomeLogger.info("Got items of %s from cache".formatted(key));
        }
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
