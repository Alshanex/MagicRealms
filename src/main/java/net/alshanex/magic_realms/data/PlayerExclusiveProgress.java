package net.alshanex.magic_realms.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tracks player milestones required to contract specific exclusive mercenaries:
 * <ul>
 *     <li>Mushroom stews consumed (Lilac)</li>
 *     <li>Pumpkin pies consumed (Catas)</li>
 *     <li>Whether a #c:bosses entity has been slain with a mace (Gojo Mojo)</li>
 * </ul>
 */
public class PlayerExclusiveProgress {
    public static final Codec<PlayerExclusiveProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("mushroom_stews", 0).forGetter(PlayerExclusiveProgress::getMushroomStewsConsumed),
            Codec.INT.optionalFieldOf("pumpkin_pies", 0).forGetter(PlayerExclusiveProgress::getPumpkinPiesConsumed),
            Codec.BOOL.optionalFieldOf("killed_boss_with_mace", false).forGetter(PlayerExclusiveProgress::hasKilledBossWithMace),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("food_eaten", Map.of()).forGetter(p -> p.foodEaten),
            ResourceLocation.CODEC.listOf().optionalFieldOf("boss_kills_with_item", List.of()).forGetter(p -> List.copyOf(p.bossKillsWithItem))
    ).apply(instance, PlayerExclusiveProgress::new));

    public static final StreamCodec<FriendlyByteBuf, PlayerExclusiveProgress> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeVarInt(data.mushroomStewsConsumed);
                buf.writeVarInt(data.pumpkinPiesConsumed);
                buf.writeBoolean(data.killedBossWithMace);
                buf.writeMap(data.foodEaten, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
                buf.writeCollection(data.bossKillsWithItem, FriendlyByteBuf::writeResourceLocation);
            },
            buf -> new PlayerExclusiveProgress(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt),
                    buf.readList(FriendlyByteBuf::readResourceLocation)
            )
    );

    private int mushroomStewsConsumed;
    private int pumpkinPiesConsumed;
    private boolean killedBossWithMace;
    private final Map<ResourceLocation, Integer> foodEaten;
    private final Set<ResourceLocation> bossKillsWithItem;

    public PlayerExclusiveProgress() {
        this(0, 0, false, Map.of(), List.of());
    }

    public PlayerExclusiveProgress(int mushroomStewsConsumed, int pumpkinPiesConsumed, boolean killedBossWithMace,
                                   Map<ResourceLocation, Integer> foodEaten, List<ResourceLocation> bossKillsWithItem) {
        this.mushroomStewsConsumed = Math.max(0, mushroomStewsConsumed);
        this.pumpkinPiesConsumed = Math.max(0, pumpkinPiesConsumed);
        this.killedBossWithMace = killedBossWithMace;
        this.foodEaten = new HashMap<>(foodEaten);
        this.bossKillsWithItem = new HashSet<>(bossKillsWithItem);
    }

    public int getMushroomStewsConsumed() {
        return mushroomStewsConsumed;
    }

    public int getPumpkinPiesConsumed() {
        return pumpkinPiesConsumed;
    }

    public boolean hasKilledBossWithMace() {
        return killedBossWithMace;
    }

    public void incrementMushroomStews() {
        this.mushroomStewsConsumed++;
    }

    public void incrementPumpkinPies() {
        this.pumpkinPiesConsumed++;
    }

    public void markKilledBossWithMace() {
        this.killedBossWithMace = true;
    }

    public int getFoodEatenCount(ResourceLocation itemId) {
        int count = foodEaten.getOrDefault(itemId, 0);
        if ("minecraft:mushroom_stew".equals(itemId.toString())) {
            count = Math.max(count, mushroomStewsConsumed);
        } else if ("minecraft:pumpkin_pie".equals(itemId.toString())) {
            count = Math.max(count, pumpkinPiesConsumed);
        }
        return count;
    }

    public void incrementFoodEaten(ResourceLocation itemId) {
        foodEaten.merge(itemId, 1, Integer::sum);
    }

    public boolean hasKilledBossWithItem(ResourceLocation itemId) {
        if ("minecraft:mace".equals(itemId.toString()) && killedBossWithMace) {
            return true;
        }
        return bossKillsWithItem.contains(itemId);
    }

    public void markKilledBossWithItem(ResourceLocation itemId) {
        bossKillsWithItem.add(itemId);
    }

    public PlayerExclusiveProgress copy() {
        return new PlayerExclusiveProgress(mushroomStewsConsumed, pumpkinPiesConsumed, killedBossWithMace,
                foodEaten, List.copyOf(bossKillsWithItem));
    }
}
