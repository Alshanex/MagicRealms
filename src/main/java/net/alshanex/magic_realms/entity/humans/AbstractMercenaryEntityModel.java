package net.alshanex.magic_realms.entity.humans;

import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobModel;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.humans.client.HeldItemPoser;
import net.alshanex.magic_realms.entity.humans.client.HeldItemPosers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;

public abstract class AbstractMercenaryEntityModel extends AbstractSpellCastingMobModel {

    private static final ResourceLocation[] ANIMATION_FALLBACKS = {
            ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "animations/better_combat.animation.json")
    };

    @Override
    public ResourceLocation getModelResource(AbstractSpellCastingMob object) {
        return ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "geo/slim_abstract_casting_mob.geo.json");
    }

    @Override
    public ResourceLocation[] getAnimationResourceFallbacks(AbstractSpellCastingMob animatable) {
        return ANIMATION_FALLBACKS;
    }

    private boolean customAnimationsRan = false;

    @Override
    public void handleAnimations(AbstractSpellCastingMob entity, long instanceId, AnimationState<AbstractSpellCastingMob> animationState, float partialTick) {
        this.customAnimationsRan = false;
        super.handleAnimations(entity, instanceId, animationState, partialTick);
        if (this.customAnimationsRan && entity instanceof AbstractMercenaryEntity human && !human.isSittingInChair()) {
            applyHeldItemPose(human, animationState);
        }
    }

    @Override
    public void setCustomAnimations(AbstractSpellCastingMob entity, long instanceId, AnimationState<AbstractSpellCastingMob> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);
        this.customAnimationsRan = true;

        if (entity instanceof AbstractMercenaryEntity human && human.isSittingInChair()) {
            GeoBone rightLeg = getAnimationProcessor().getBone("right_leg");
            GeoBone leftLeg = getAnimationProcessor().getBone("left_leg");

            if (rightLeg != null && leftLeg != null) {
                // 90-degree forward rotation for sitting
                rightLeg.setRotX((float) Math.toRadians(90));
                leftLeg.setRotX((float) Math.toRadians(90));

                // Add leg separation (spread them apart slightly)
                rightLeg.setRotY((float) Math.toRadians(-10)); // Rotate right leg slightly outward
                leftLeg.setRotY((float) Math.toRadians(10));   // Rotate left leg slightly outward

                // Optional: slight Z rotation for more natural pose
                rightLeg.setRotZ((float) Math.toRadians(5));
                leftLeg.setRotZ((float) Math.toRadians(-5));
            }
        }
    }

    private void applyHeldItemPose(AbstractMercenaryEntity human,
                                   AnimationState<AbstractSpellCastingMob> animationState) {
        if (HeldItemPosers.isEmpty()) return;
        if (human.isCasting() || human.isAnimating() || human.isDrinkingPotion()) return;

        ItemStack main = human.getMainHandItem();
        HeldItemPoser poser = HeldItemPosers.find(main);
        if (poser == null) return;

        boolean rightHanded = !human.isLeftHanded();
        GeoBone right = getAnimationProcessor().getBone("right_arm");
        GeoBone left = getAnimationProcessor().getBone("left_arm");
        GeoBone mainHand = getAnimationProcessor().getBone(rightHanded ? "bipedHandRight" : "bipedHandLeft");

        poser.pose(new HeldItemPoser.Context(
                human, main, rightHanded,
                rightHanded ? right : left,
                rightHanded ? left : right,
                mainHand,
                getAnimationProcessor().getBone("head"),
                animationState.getPartialTick()
        ));
    }
}
