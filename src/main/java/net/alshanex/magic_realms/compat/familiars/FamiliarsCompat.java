package net.alshanex.magic_realms.compat.familiars;

import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Optional integration bridge for FamiliarsLib + Alshanex's Familiars.
 * Guarded by {@link #isLoaded()} so familiar classes are never loaded when absent.
 */
public final class FamiliarsCompat {

    public static final String MODID = "familiarslib";
    public static final String ALSHANEX_FAMILIARS_MODID = "alshanex_familiars";

    private FamiliarsCompat() {}

    public static boolean isLoaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded(MODID) && list.isLoaded(ALSHANEX_FAMILIARS_MODID);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(AlshanexFamiliarHelper::onFamiliarDeath);
    }

    public static void tickMercenary(AbstractMercenaryEntity merc) {
        AlshanexFamiliarHelper.tickMercenary(merc);
    }

    public static void onMercenaryPermanentDeath(AbstractMercenaryEntity merc) {
        AlshanexFamiliarHelper.onMercenaryPermanentDeath(merc);
    }

    public static boolean isAlliedFamiliar(AbstractMercenaryEntity self, Entity entity) {
        return AlshanexFamiliarHelper.isAlliedFamiliar(self, entity);
    }

    public static boolean isBoundFamiliar(AbstractMercenaryEntity self, LivingEntity candidate) {
        return AlshanexFamiliarHelper.isBoundFamiliar(self, candidate);
    }
}
