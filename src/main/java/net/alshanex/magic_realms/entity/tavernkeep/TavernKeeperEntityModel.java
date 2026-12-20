package net.alshanex.magic_realms.entity.tavernkeep;

import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobModel;
import net.alshanex.magic_realms.MagicRealms;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;

import java.lang.reflect.Field;

public class TavernKeeperEntityModel extends AbstractSpellCastingMobModel {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "textures/entity/human/tavernkeep.png");
    private static final Field LAST_RENDERED_INSTANCE_FIELD = resolveLastRenderedField();

    private static Field resolveLastRenderedField() {
        try {
            Field f = AbstractSpellCastingMobModel.class.getDeclaredField("lastRenderedInstance");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Override
    public ResourceLocation getTextureResource(AbstractSpellCastingMob object) {
        return TEXTURE;
    }

    @Override
    public void handleAnimations(AbstractSpellCastingMob animatable, long instanceId,
                                 AnimationState<AbstractSpellCastingMob> animationState, float partialTick) {
        // Prevent AbstractSpellCastingMobModel from skipping bone updates on pause or Iris/Oculus shadow+main passes.
        if (LAST_RENDERED_INSTANCE_FIELD != null) {
            try {
                LAST_RENDERED_INSTANCE_FIELD.setLong(this, -1L);
            } catch (IllegalAccessException ignored) {}
        }
        super.handleAnimations(animatable, instanceId, animationState, partialTick);
    }
}
