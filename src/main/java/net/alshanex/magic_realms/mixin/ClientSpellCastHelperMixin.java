package net.alshanex.magic_realms.mixin;

import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.config.ClientConfigs;
import io.redspace.ironsspellbooks.player.ClientSpellCastHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ClientSpellCastHelper.class)
public class ClientSpellCastHelperMixin {

    @Inject(
            method = "handleClientBoundOnCastStarted",
            at = @At(
                    value = "INVOKE",
                    target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;onClientPreCast(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lio/redspace/ironsspellbooks/api/magic/MagicData;)V"
            )
    )
    private static void magic_realms$useDrumCastAnimation(UUID castingEntityId, String spellId, int spellLevel, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var player = mc.level.getPlayerByUUID(castingEntityId);
        if (!(player instanceof AbstractClientPlayer clientPlayer)) return;
        if (!clientPlayer.getMainHandItem().is(MRItems.MARCUS_DRUM.get())
                && !clientPlayer.getOffhandItem().is(MRItems.MARCUS_DRUM.get())) {
            return;
        }

        var spell = SpellRegistry.getSpell(spellId);
        if (spell == null) return;
        CastType castType = spell.getCastType();
        if (castType != CastType.LONG && castType != CastType.CONTINUOUS) return;

        ResourceLocation animId = ResourceLocation.fromNamespaceAndPath(
                MagicRealms.MODID,
                castType == CastType.CONTINUOUS ? "drum_cast_loop" : "drum_cast"
        );
        if (!(PlayerAnimationRegistry.getAnimation(animId) instanceof KeyframeAnimation keyframeAnim)) return;

        @SuppressWarnings("unchecked")
        var playerAnimationData = (ModifierLayer<IAnimation>) PlayerAnimationAccess
                .getPlayerAssociatedData(clientPlayer)
                .get(SpellAnimations.ANIMATION_RESOURCE);
        if (playerAnimationData == null) return;

        var animPlayer = new KeyframeAnimationPlayer(keyframeAnim);
        if (ClientConfigs.SHOW_FIRST_PERSON_ARMS.get() || ClientConfigs.SHOW_FIRST_PERSON_ITEMS.get()) {
            boolean armsFlag = ClientConfigs.SHOW_FIRST_PERSON_ARMS.get();
            boolean itemsFlag = ClientConfigs.SHOW_FIRST_PERSON_ITEMS.get();
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration(armsFlag, armsFlag, itemsFlag, itemsFlag));
        } else {
            animPlayer.setFirstPersonMode(FirstPersonMode.DISABLED);
        }

        if (castType == CastType.LONG) {
            int effectiveCastTime = Math.max(1, spell.getEffectiveCastTime(spellLevel, clientPlayer));
            float speed = 20.0f / (float) effectiveCastTime;
            var scaledLayer = new ModifierLayer<IAnimation>(animPlayer);
            scaledLayer.addModifier(new SpeedModifier(speed), 0);
            playerAnimationData.replaceAnimationWithFade(
                    AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), scaledLayer, true
            );
        } else {
            playerAnimationData.replaceAnimationWithFade(
                    AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), animPlayer, true
            );
        }
    }
}
