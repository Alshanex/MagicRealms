package net.alshanex.magic_realms.util.humans.profiles;

import net.minecraft.util.RandomSource;

import java.util.*;
import java.util.function.Predicate;

/**
 * Immutable in-memory catalog of mercenary profiles loaded from datapacks.
 */
public final class MercenaryProfileCatalog {

    public static final MercenaryProfileCatalog EMPTY = new MercenaryProfileCatalog(List.of());

    private final List<MercenaryProfile> all;
    private final Map<String, MercenaryProfile> byId;

    public MercenaryProfileCatalog(List<MercenaryProfile> profiles) {
        this.all = List.copyOf(profiles);
        Map<String, MercenaryProfile> m = new HashMap<>();
        for (MercenaryProfile p : profiles) {
            if (p.id() == null || p.id().isEmpty()) continue;
            m.put(p.id(), p);
        }
        this.byId = Collections.unmodifiableMap(m);
    }

    public List<MercenaryProfile> all() { return all; }
    public boolean isEmpty() { return all.isEmpty(); }
    public int size() { return all.size(); }

    public MercenaryProfile byId(String id) {
        return id == null ? null : byId.get(id);
    }

    public boolean contains(String id) {
        return id != null && byId.containsKey(id);
    }

    public MercenaryProfile pickRandom(RandomSource random) {
        return pickRandomFiltered(random, p -> true);
    }

    public MercenaryProfile pickRandomFiltered(RandomSource random, Predicate<MercenaryProfile> filter) {
        if (all.isEmpty()) return null;

        int total = 0;
        for (MercenaryProfile p : all) {
            if (!p.inRandomPool()) continue;
            if (!filter.test(p)) continue;
            total += Math.max(1, p.weight());
        }
        if (total <= 0) return null;

        int roll = random.nextInt(total);
        int acc = 0;
        for (MercenaryProfile p : all) {
            if (!p.inRandomPool()) continue;
            if (!filter.test(p)) continue;
            acc += Math.max(1, p.weight());
            if (roll < acc) return p;
        }
        for (MercenaryProfile p : all) {
            if (p.inRandomPool() && filter.test(p)) return p;
        }
        return null;
    }
}
