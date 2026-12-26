package net.alshanex.magic_realms.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Tracks a player's standing between the two divine factions:
 * <ul>
 *     <li><b>Preservationists</b> ({@code > 0}): Gods who uphold the pact and protect humanity.</li>
 *     <li><b>Eradicators</b> ({@code < 0}): Gods who seek to break the pact and wipe out humanity.</li>
 * </ul>
 * Score is clamped to {@code [-100, +100]} with {@code 0} as neutral.
 */
public class GodsReputationData {
    public static final int MIN_REPUTATION = -100;
    public static final int MAX_REPUTATION = 100;

    public static final Codec<GodsReputationData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("reputation", 0).forGetter(GodsReputationData::getReputation),
            Codec.INT.optionalFieldOf("monster_kill_progress", 0).forGetter(GodsReputationData::getMonsterKillProgress)
    ).apply(instance, GodsReputationData::new));

    public static final StreamCodec<ByteBuf, GodsReputationData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GodsReputationData::getReputation,
            ByteBufCodecs.VAR_INT, GodsReputationData::getMonsterKillProgress,
            GodsReputationData::new
    );

    public enum GodFaction {
        PRESERVATIONISTS("preservationists"),
        NEUTRAL("neutral"),
        ERADICATORS("eradicators");

        private final String id;

        GodFaction(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return "reputation.magic_realms.faction." + id;
        }
    }

    public enum ReputationTier {
        PRESERVATIONIST_CHAMPION("preservationist_champion", GodFaction.PRESERVATIONISTS),
        PRESERVATIONIST_FAVORED("preservationist_favored", GodFaction.PRESERVATIONISTS),
        NEUTRAL("neutral", GodFaction.NEUTRAL),
        ERADICATOR_TOUCHED("eradicator_touched", GodFaction.ERADICATORS),
        ERADICATOR_CHAMPION("eradicator_champion", GodFaction.ERADICATORS);

        private final String id;
        private final GodFaction faction;

        ReputationTier(String id, GodFaction faction) {
            this.id = id;
            this.faction = faction;
        }

        public String getId() {
            return id;
        }

        public GodFaction getFaction() {
            return faction;
        }

        public String getTranslationKey() {
            return "reputation.magic_realms.tier." + id;
        }

        public static ReputationTier fromScore(int score) {
            if (score >= 60) return PRESERVATIONIST_CHAMPION;
            if (score >= 20) return PRESERVATIONIST_FAVORED;
            if (score <= -60) return ERADICATOR_CHAMPION;
            if (score <= -20) return ERADICATOR_TOUCHED;
            return NEUTRAL;
        }
    }

    private int reputation;
    private int monsterKillProgress;

    public GodsReputationData() {
        this(0, 0);
    }

    public GodsReputationData(int reputation, int monsterKillProgress) {
        this.reputation = clamp(reputation);
        this.monsterKillProgress = Math.max(0, monsterKillProgress);
    }

    public int getReputation() {
        return reputation;
    }

    public void setReputation(int reputation) {
        this.reputation = clamp(reputation);
    }

    public static final int PRESERVATIONIST_THRESHOLD = 20;
    public static final int ERADICATOR_THRESHOLD = -20;

    public int shift(int delta) {
        int before = this.reputation;
        int next = clamp(this.reputation + delta);
        if (before >= PRESERVATIONIST_THRESHOLD) {
            next = Math.max(PRESERVATIONIST_THRESHOLD, next);
        } else if (before <= ERADICATOR_THRESHOLD) {
            next = Math.min(ERADICATOR_THRESHOLD, next);
        }
        this.reputation = next;
        return this.reputation - before;
    }

    public int getMonsterKillProgress() {
        return monsterKillProgress;
    }

    public boolean incrementMonsterKillProgress() {
        monsterKillProgress++;
        if (monsterKillProgress >= 5) {
            monsterKillProgress = 0;
            return true;
        }
        return false;
    }

    public ReputationTier getTier() {
        return ReputationTier.fromScore(reputation);
    }

    public GodFaction getFaction() {
        return getTier().getFaction();
    }

    public boolean isPreservationistFavored() {
        return reputation >= 20;
    }

    public boolean isPreservationistChampion() {
        return reputation >= 60;
    }

    public boolean isDistrusted() {
        return reputation <= -20;
    }

    public boolean isEnemyOfHumanity() {
        return reputation <= -60;
    }

    public GodsReputationData copy() {
        return new GodsReputationData(this.reputation, this.monsterKillProgress);
    }

    private static int clamp(int value) {
        return Math.max(MIN_REPUTATION, Math.min(MAX_REPUTATION, value));
    }
}
