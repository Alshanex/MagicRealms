package net.alshanex.magic_realms.item;

import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Consumable item with a 50% chance to reset the user's Gods Reputation back to neutral (0),
 * and a 50% chance to do nothing.
 */
public class CoinOfFateItem extends Item {

    public CoinOfFateItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.getRandom().nextBoolean()) {
                GodsReputationManager.setReputation(serverPlayer, 0);
                level.playSound(null, player.blockPosition(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
                serverPlayer.sendSystemMessage(
                        Component.translatable("message.magic_realms.coin_of_fate.success")
                                .withStyle(ChatFormatting.GOLD));
            } else {
                level.playSound(null, player.blockPosition(),
                        SoundEvents.ANCIENT_DEBRIS_HIT, SoundSource.PLAYERS, 0.8f, 0.7f);
                serverPlayer.sendSystemMessage(
                        Component.translatable("message.magic_realms.coin_of_fate.nothing")
                                .withStyle(ChatFormatting.GRAY));
            }

            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 20);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.magic_realms.coin_of_fate")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
