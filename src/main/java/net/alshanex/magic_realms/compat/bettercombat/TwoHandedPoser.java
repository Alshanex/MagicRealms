package net.alshanex.magic_realms.compat.bettercombat;

import net.alshanex.magic_realms.entity.humans.client.HeldItemPoser;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Locale;

/**
 * Applies Better Combat's exact two-handed idle arm poses onto mercenaries.
 */
public class TwoHandedPoser implements HeldItemPoser {

    @Override
    public boolean appliesTo(ItemStack stack) {
        return BetterCombatCompat.isLoaded() && BetterCombatHelper.isTwoHanded(stack);
    }

    @Override
    public void pose(Context ctx) {
        GeoBone main = ctx.shootingArm();
        GeoBone off = ctx.supportArm();
        if (main == null || off == null) return;

        String pose = BetterCombatHelper.getTwoHandedPose(ctx.stack()).toLowerCase(Locale.ROOT);
        float sideSign = ctx.heldInRightArm() ? 1.0f : -1.0f;

        if (pose.contains("polearm")) {
            applyArm(main, -0.325f, -0.056f, -0.105f, -0.144f, 0.0f, 0.0f, sideSign);
            applyArm(off, 0.594f, -0.819f, 0.235f, -1.102f, 0.0f, -2.619f, sideSign);
            if (ctx.mainHand() != null) {
                var handInit = ctx.mainHand().getInitialSnapshot();
                ctx.mainHand().setRotX(handInit.getRotX() + 0.45f);
                ctx.mainHand().setRotY(handInit.getRotY() + 0.25f * sideSign);
                ctx.mainHand().setRotZ(handInit.getRotZ() - 0.15f * sideSign);
            }
        } else if (pose.contains("heavy")) {
            applyArm(main, 0.641f, 0.332f, -0.268f, 0.0f, 0.0f, 0.0f, sideSign);
            applyArm(off, 1.218f, -0.581f, -0.280f, 0.0f, 0.0f, 0.0f, sideSign);
        } else if (pose.contains("katana")) {
            applyArm(main, 0.534f, 0.065f, -0.220f, -0.144f, 0.0f, 1.858f, sideSign);
            applyArm(off, 0.495f, -0.880f, 0.568f, -1.102f, 0.0f, -2.619f, sideSign);
        } else if (pose.contains("scythe")) {
            applyArm(main, -0.307f, -0.334f, 0.124f, -0.144f, 0.0f, 1.858f, sideSign);
            applyArm(off, 0.495f, -0.880f, 0.568f, -1.102f, 0.0f, -2.619f, sideSign);
        } else {
            // pose_two_handed_sword (default)
            applyArm(main, 1.147f, 0.495f, -0.169f, 0.009f, -0.657f, 0.968f, sideSign);
            applyArm(off, 1.080f, -0.860f, 0.083f, -0.278f, -0.561f, 0.0f, sideSign);
        }
    }

    private static void applyArm(GeoBone bone, float rotX, float rotY, float rotZ,
                                 float dx, float dy, float dz, float sideSign) {
        var init = bone.getInitialSnapshot();
        bone.setRotX(init.getRotX() + rotX);
        bone.setRotY(init.getRotY() + rotY * sideSign);
        bone.setRotZ(init.getRotZ() + rotZ * sideSign);
        bone.setPosX(init.getOffsetX() + dx * sideSign);
        bone.setPosY(init.getOffsetY() + dy);
        bone.setPosZ(init.getOffsetZ() + dz);
    }
}
