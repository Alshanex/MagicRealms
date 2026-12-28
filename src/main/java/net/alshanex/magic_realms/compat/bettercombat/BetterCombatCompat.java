package net.alshanex.magic_realms.compat.bettercombat;

import net.neoforged.fml.ModList;

/**
 * Safe entry point for optional Better Combat integration.
 */
public final class BetterCombatCompat {
    private static Boolean loaded;

    private BetterCombatCompat() {}

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get().isLoaded("bettercombat");
        }
        return loaded;
    }
}
