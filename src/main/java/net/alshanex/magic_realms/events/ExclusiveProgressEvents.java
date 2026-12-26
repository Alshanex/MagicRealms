package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.PlayerExclusiveProgress;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Tracks player milestones for exclusive mercenary contract unlocks.
 */
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ExclusiveProgressEvents {

    private static final TagKey<EntityType<?>> C_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));

    @SubscribeEvent
    public static void onItemConsumed(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack item = event.getItem();
        boolean changed = false;
        PlayerExclusiveProgress data = player.getData(MRDataAttachments.EXCLUSIVE_PROGRESS).copy();

        if (item.has(DataComponents.FOOD) || item.getFoodProperties(player) != null) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item.getItem());
            data.incrementFoodEaten(itemId);
            changed = true;
        }
        if (item.is(Items.MUSHROOM_STEW)) {
            data.incrementMushroomStews();
            changed = true;
        } else if (item.is(Items.PUMPKIN_PIE)) {
            data.incrementPumpkinPies();
            changed = true;
        }

        if (changed) {
            player.setData(MRDataAttachments.EXCLUSIVE_PROGRESS, data);
        }
    }

    @SubscribeEvent
    public static void onBossKilledWithMace(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!event.getEntity().getType().is(C_BOSSES)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;

        ItemStack weapon = event.getSource().getWeaponItem();
        ItemStack activeWeapon = (weapon != null && !weapon.isEmpty()) ? weapon : player.getMainHandItem();
        boolean usedMace = (weapon != null && weapon.getItem() instanceof MaceItem)
                || player.getMainHandItem().getItem() instanceof MaceItem;

        PlayerExclusiveProgress data = player.getData(MRDataAttachments.EXCLUSIVE_PROGRESS).copy();
        boolean changed = false;

        if (!activeWeapon.isEmpty()) {
            ResourceLocation weaponId = BuiltInRegistries.ITEM.getKey(activeWeapon.getItem());
            if (!data.hasKilledBossWithItem(weaponId)) {
                data.markKilledBossWithItem(weaponId);
                changed = true;
            }
        }
        if (usedMace && !data.hasKilledBossWithMace()) {
            data.markKilledBossWithMace();
            changed = true;
        }
        if (changed) {
            player.setData(MRDataAttachments.EXCLUSIVE_PROGRESS, data);
        }
    }
}
