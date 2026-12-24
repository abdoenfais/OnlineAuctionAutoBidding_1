package com.auction.engine;

import com.auction.model.Identifiable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic store for identifiable entities: unique ids, case-insensitive lookup, insertion order.
 * Not synchronized by itself; {@link AuctionHouse} guards every access.
 */
public final class Repository<E extends Identifiable> {
    private final Map<String, E> entries = new LinkedHashMap<>();
    private final String entityName;

    public Repository(String entityName) {
        this.entityName = Objects.requireNonNull(entityName);
    }

    public void add(E entity) {
        Objects.requireNonNull(entity, entityName + " مطلوب");
        if (entries.putIfAbsent(key(entity.getId()), entity) != null) {
            throw new IllegalArgumentException("معرّف " + entityName + " مكرر: " + entity.getId());
        }
    }

    public Optional<E> find(String id) {
        return Optional.ofNullable(id == null ? null : entries.get(key(id)));
    }

    public E require(String id) {
        return find(id).orElseThrow(() ->
                new IllegalArgumentException("لم يتم العثور على " + entityName + ": " + id));
    }

    public List<E> findAll() {
        return new ArrayList<>(entries.values());
    }

    public List<E> findAll(Predicate<? super E> filter) {
        List<E> result = findAll();
        result.removeIf(filter.negate());
        return result;
    }

    public int size() { return entries.size(); }

    private static String key(String id) { return id.trim().toUpperCase(Locale.ROOT); }
}
