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
import io.redspace.ironsspellbooks.player.ClientInputEvents;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.player.ClientSpellCastHelper;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.registry.MRItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ClientSpellCastHelper.class)
public class ClientSpellCastHelperMixin {

    @Inject(method = "handleClientBoundOnCastStarted", at = @At("HEAD"), cancellable = true)
    private static void magic_realms$useDrumCastAnimation(UUID castingEntityId, String spellId, int spellLevel, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var player = mc.level.getPlayerByUUID(castingEntityId);
        if (!(player instanceof AbstractClientPlayer clientPlayer)) return;
        if (!magic_realms$isHoldingDrum(clientPlayer)) return;

        var spell = SpellRegistry.getSpell(spellId);
        if (spell == null) return;
        CastType castType = spell.getCastType();
        if (castType != CastType.LONG && castType != CastType.CONTINUOUS) return;

        float speed = 1.0f;
        if (castType == CastType.LONG) {
            int effectiveCastTime = Math.max(10, spell.getEffectiveCastTime(spellLevel, clientPlayer));
            speed = 67.0f / (float) effectiveCastTime;
        }

        String animName = castType == CastType.CONTINUOUS ? "drum_cast_loop" : "drum_cast";
        if (magic_realms$playDrumAnimation(clientPlayer, animName, speed)) {
            spell.onClientPreCast(clientPlayer.level(), spellLevel, clientPlayer, clientPlayer.getUsedItemHand(), null);
            ci.cancel();
        }
    }

    @Inject(method = "handleClientBoundOnCastFinished", at = @At("HEAD"), cancellable = true)
    private static void magic_realms$useDrumCastFinish(UUID castingEntityId, String spellId, boolean cancelled, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var player = mc.level.getPlayerByUUID(castingEntityId);
        if (!(player instanceof AbstractClientPlayer clientPlayer)) return;
        if (!magic_realms$isHoldingDrum(clientPlayer)) return;

        var spell = SpellRegistry.getSpell(spellId);
        if (spell == null) return;

        ClientMagicData.resetClientCastState(castingEntityId);
        if (!cancelled && spell.getCastType() == CastType.INSTANT) {
            magic_realms$playDrumAnimation(clientPlayer, "drum_cast_instant", 1.35f);
        } else {
            @SuppressWarnings("unchecked")
            var playerAnimationData = (ModifierLayer<IAnimation>) PlayerAnimationAccess
                    .getPlayerAssociatedData(clientPlayer)
                    .get(SpellAnimations.ANIMATION_RESOURCE);
            if (playerAnimationData != null) {
                playerAnimationData.replaceAnimationWithFade(
                        AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), null, false
                );
            }
        }

        if (cancelled && spell.stopSoundOnCancel()) {
            spell.getCastStartSound().ifPresent(soundEvent ->
                    Minecraft.getInstance().getSoundManager().stop(soundEvent.getLocation(), null));
        }
        if (mc.player != null && castingEntityId.equals(mc.player.getUUID()) && ClientInputEvents.isUseKeyDown()) {
            ClientInputEvents.hasReleasedSinceCasting = false;
        }
        ci.cancel();
    }

    @Unique
    private static boolean magic_realms$isHoldingDrum(AbstractClientPlayer player) {
        return player.getMainHandItem().is(MRItems.MARCUS_DRUM.get())
                || player.getOffhandItem().is(MRItems.MARCUS_DRUM.get());
    }

    @Unique
    private static boolean magic_realms$playDrumAnimation(AbstractClientPlayer clientPlayer, String animName, float speed) {
        ResourceLocation animId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, animName);
        if (!(PlayerAnimationRegistry.getAnimation(animId) instanceof KeyframeAnimation keyframeAnim)) {
            MagicRealms.LOGGER.warn("Missing player animation for Marcus Drum: {}", animId);
            return false;
        }

        @SuppressWarnings("unchecked")
        var playerAnimationData = (ModifierLayer<IAnimation>) PlayerAnimationAccess
                .getPlayerAssociatedData(clientPlayer)
                .get(SpellAnimations.ANIMATION_RESOURCE);
        if (playerAnimationData == null) return false;

        var animPlayer = new KeyframeAnimationPlayer(keyframeAnim);
        if (ClientConfigs.SHOW_FIRST_PERSON_ARMS.get() || ClientConfigs.SHOW_FIRST_PERSON_ITEMS.get()) {
            boolean armsFlag = ClientConfigs.SHOW_FIRST_PERSON_ARMS.get();
            boolean itemsFlag = ClientConfigs.SHOW_FIRST_PERSON_ITEMS.get();
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration(armsFlag, armsFlag, itemsFlag, itemsFlag));
        } else {
            animPlayer.setFirstPersonMode(FirstPersonMode.DISABLED);
        }

        IAnimation animToPlay = animPlayer;
        if (Math.abs(speed - 1.0f) > 0.01f) {
            var scaledLayer = new ModifierLayer<IAnimation>(animPlayer);
            scaledLayer.addModifier(new SpeedModifier(speed), 0);
            animToPlay = scaledLayer;
        }

        playerAnimationData.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), animToPlay, true
        );
        return true;
    }
}
