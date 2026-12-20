package net.alshanex.magic_realms.events;

import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.entity.humans.AbstractMercenaryEntity;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;

/**
 * Spawns each of the 8 exclusive mercenaries in their signature biome or structure
 * when a player explores there, subject to {@link ExclusiveMercenaryTracker}'s 1-per-world limit.
 */
@EventBusSubscriber(modid = MagicRealms.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ExclusiveMercenarySpawner {

    private static final ResourceLocation MOUNTAIN_TOWER_ID =
            ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "mountain_tower");
    private static final int CHECK_INTERVAL_TICKS = 100; // 5 seconds

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isSpectator()) return;
        if (player.tickCount % CHECK_INTERVAL_TICKS != 0) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        // If all 8 exclusives already exist in this world, skip immediately.
        if (ExclusiveMercenaryTracker.getExclusiveMercenaryCount(level) >= 8) {
            return;
        }

        BlockPos pos = player.blockPosition();

        if (level.dimension() == Level.END) {
            trySpawnAlshanex(level, player, pos);
            return;
        }

        if (level.dimension() != Level.OVERWORLD) {
            return;
        }

        // Structure-based spawns (high priority when player enters structure)
        if (trySpawnInStructure(level, pos, BuiltinStructures.ANCIENT_CITY.location(), MREntityRegistry.ACE.get())) return;
        if (trySpawnInStructure(level, pos, MOUNTAIN_TOWER_ID, MREntityRegistry.AMADEUS.get())) return;
        if (trySpawnInStructure(level, pos, BuiltinStructures.STRONGHOLD.location(), MREntityRegistry.GOJO_MOJO.get())) return;

        // Geode-based spawn (Catas)
        if (pos.getY() <= 55 && trySpawnCatasInGeode(level, pos)) return;

        // Biome-based spawns (surface exploration)
        Holder<Biome> biome = level.getBiome(pos);
        RandomSource rng = level.getRandom();
        if (rng.nextFloat() < 0.35f) {
            if (biome.is(BiomeTags.IS_FOREST)) {
                trySpawnInBiomeSurface(level, pos, MREntityRegistry.ALIANA.get());
            } else if (biome.is(Tags.Biomes.IS_MUSHROOM) || biome.is(Biomes.MUSHROOM_FIELDS)) {
                trySpawnInBiomeSurface(level, pos, MREntityRegistry.LILAC.get());
            } else if (biome.is(Tags.Biomes.IS_DESERT) || biome.is(Biomes.DESERT)) {
                trySpawnInBiomeSurface(level, pos, MREntityRegistry.JARA.get());
            }
        }
    }

    private static void trySpawnAlshanex(ServerLevel level, ServerPlayer player, BlockPos pos) {
        EntityType<? extends AbstractMercenaryEntity> type = MREntityRegistry.ALSHANEX.get();
        if (!ExclusiveMercenaryTracker.canSpawnExclusiveMercenary(level, type)) return;
        // Outer End islands are >= 900 blocks from the main dragon island
        if (player.position().horizontalDistance() < 900.0) return;

        Holder<Biome> biome = level.getBiome(pos);
        if (!biome.is(Biomes.END_HIGHLANDS) && !biome.is(Biomes.END_MIDLANDS)
                && !biome.is(Biomes.SMALL_END_ISLANDS) && !biome.is(Biomes.END_BARRENS)) {
            return;
        }
        if (level.getRandom().nextFloat() >= 0.40f) return;

        trySpawnInBiomeSurface(level, pos, type);
    }

    private static boolean trySpawnInStructure(ServerLevel level, BlockPos playerPos, ResourceLocation structureId,
                                               EntityType<? extends AbstractMercenaryEntity> type) {
        if (!ExclusiveMercenaryTracker.canSpawnExclusiveMercenary(level, type)) return false;

        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(structureId);
        if (structure == null) return false;

        StructureStart start = level.structureManager().getStructureWithPieceAt(playerPos, structure);
        if (!start.isValid()) return false;

        BlockPos spawnPos = findSafeSpotNear(level, playerPos, 6, 20, false);
        if (spawnPos == null) return false;

        return spawnExclusive(level, type, spawnPos);
    }

    private static boolean trySpawnCatasInGeode(ServerLevel level, BlockPos playerPos) {
        EntityType<? extends AbstractMercenaryEntity> type = MREntityRegistry.CATAS.get();
        if (!ExclusiveMercenaryTracker.canSpawnExclusiveMercenary(level, type)) return false;

        RandomSource rng = level.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = rng.nextIntBetweenInclusive(-12, 12);
            int dy = rng.nextIntBetweenInclusive(-6, 6);
            int dz = rng.nextIntBetweenInclusive(-12, 12);
            BlockPos check = playerPos.offset(dx, dy, dz);
            var state = level.getBlockState(check);
            if (state.is(Blocks.BUDDING_AMETHYST) || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.AMETHYST_CLUSTER)) {
                BlockPos safe = findSafeSpotNear(level, check, 1, 5, false);
                if (safe != null) {
                    return spawnExclusive(level, type, safe);
                }
            }
        }
        return false;
    }

    private static boolean trySpawnInBiomeSurface(ServerLevel level, BlockPos playerPos,
                                                  EntityType<? extends AbstractMercenaryEntity> type) {
        if (!ExclusiveMercenaryTracker.canSpawnExclusiveMercenary(level, type)) return false;
        BlockPos spawnPos = findSafeSpotNear(level, playerPos, 12, 28, true);
        if (spawnPos == null) return false;
        return spawnExclusive(level, type, spawnPos);
    }

    @Nullable
    private static BlockPos findSafeSpotNear(ServerLevel level, BlockPos center, int minDist, int maxDist, boolean surface) {
        RandomSource rng = level.getRandom();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double dist = minDist + rng.nextDouble() * (maxDist - minDist);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);

            if (surface) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y <= level.getMinBuildHeight() + 2) continue;
                BlockPos candidate = new BlockPos(x, y, z);
                if (isWalkable(level, candidate)) return candidate;
            } else {
                for (int dy = -4; dy <= 4; dy++) {
                    BlockPos candidate = new BlockPos(x, center.getY() + dy, z);
                    if (isWalkable(level, candidate)) return candidate;
                }
            }
        }
        return null;
    }

    private static boolean isWalkable(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isSolidRender(level, below)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir();
    }

    private static boolean spawnExclusive(ServerLevel level, EntityType<? extends AbstractMercenaryEntity> type, BlockPos pos) {
        if (!ExclusiveMercenaryTracker.canSpawnExclusiveMercenary(level, type)) return false;
        AbstractMercenaryEntity entity = type.create(level);
        if (entity == null) return false;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
        return level.addFreshEntity(entity);
    }
}
