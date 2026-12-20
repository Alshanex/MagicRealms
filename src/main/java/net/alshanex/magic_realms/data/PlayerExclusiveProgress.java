package net.alshanex.magic_realms.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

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
            Codec.BOOL.optionalFieldOf("killed_boss_with_mace", false).forGetter(PlayerExclusiveProgress::hasKilledBossWithMace)
    ).apply(instance, PlayerExclusiveProgress::new));

    public static final StreamCodec<ByteBuf, PlayerExclusiveProgress> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayerExclusiveProgress::getMushroomStewsConsumed,
            ByteBufCodecs.VAR_INT, PlayerExclusiveProgress::getPumpkinPiesConsumed,
            ByteBufCodecs.BOOL, PlayerExclusiveProgress::hasKilledBossWithMace,
            PlayerExclusiveProgress::new
    );

    private int mushroomStewsConsumed;
    private int pumpkinPiesConsumed;
    private boolean killedBossWithMace;

    public PlayerExclusiveProgress() {
        this(0, 0, false);
    }

    public PlayerExclusiveProgress(int mushroomStewsConsumed, int pumpkinPiesConsumed, boolean killedBossWithMace) {
        this.mushroomStewsConsumed = Math.max(0, mushroomStewsConsumed);
        this.pumpkinPiesConsumed = Math.max(0, pumpkinPiesConsumed);
        this.killedBossWithMace = killedBossWithMace;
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

    public PlayerExclusiveProgress copy() {
        return new PlayerExclusiveProgress(mushroomStewsConsumed, pumpkinPiesConsumed, killedBossWithMace);
    }
}
