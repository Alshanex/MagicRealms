package net.alshanex.magic_realms.world.dimension;

import io.redspace.ironsspellbooks.block.inscription_table.InscriptionTableBlock;
import io.redspace.ironsspellbooks.registries.BlockRegistry;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.block.IcePedestalBlock;
import net.alshanex.magic_realms.block.IceTombBlock;
import net.alshanex.magic_realms.entity.marcus.MarcusEntity;
import net.alshanex.magic_realms.registry.MRBlocks;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.Optional;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;

/**
 * Generates and resets Marcus Thorpan's Sanctuary at (0, 64, 0) in {@link MRDimensions#MARCUS_SANCTUARY}:
 * <ul>
 *   <li>Surface: a large, spacious Igloo decorated for an Ice & Blood mage (Ilisiitsoq), with a central Ice Throne and a hidden shaft behind it.</li>
 *   <li>Underground: an organic frozen cavern housing the Frozen Graves (Blood Ice lake, single central Ice Pedestal altar, 17 skeleton Ice Tombs, and Lila's Hatted Ice Tomb).</li>
 * </ul>
 */
public final class MarcusSanctuaryGenerator {
    private MarcusSanctuaryGenerator() {}

    public static final BlockPos PLAYER_SPAWN = new BlockPos(0, 64, 29);

    private static final int ARENA_MIN_X = -30;
    private static final int ARENA_MAX_X = 30;
    private static final int ARENA_MIN_Y = 16;
    private static final int ARENA_MAX_Y = 88;
    private static final int ARENA_MIN_Z = -30;
    private static final int ARENA_MAX_Z = 30;

    private static final int SURFACE_Y = 64;
    private static final double SANCTUARY_BORDER_SIZE = 200.0;
    private static final AABB SANCTUARY_BOUNDS = new AABB(-100, -64, -100, 100, 320, 100);

    private static final Queue<Runnable> PENDING_STAGES = new ArrayDeque<>();

    public static void ensureInitialized(ServerLevel level) {
        flushPendingGeneration();
        MarcusSanctuarySavedData data = MarcusSanctuarySavedData.get(level);
        if (!data.isInitialized()) {
            enqueueSanctuaryStages(level, true);
            flushPendingGeneration();
        }
    }

    public static boolean needsReset(ServerLevel level) {
        if (!level.getEntitiesOfClass(ChimeraEntity.class, SANCTUARY_BOUNDS).isEmpty()) {
            return true;
        }
        var marcuses = level.getEntitiesOfClass(MarcusEntity.class, SANCTUARY_BOUNDS);
        if (marcuses.size() != 1) {
            return true;
        }
        MarcusEntity m = marcuses.get(0);
        return !m.isAlive()
                || m.getIntroState() != MarcusEntity.INTRO_SITTING
                || m.getPhase() != 1
                || m.getHealth() < m.getMaxHealth();
    }

    public static void resetIfNeeded(ServerLevel level) {
        if (!level.players().isEmpty()) return;
        if (!PENDING_STAGES.isEmpty()) return;
        MarcusSanctuarySavedData data = MarcusSanctuarySavedData.get(level);
        if (data.isArenaDirty()) {
            enqueueSanctuaryStages(level, false);
        }
    }

    public static void tickPendingGeneration() {
        Runnable stage = PENDING_STAGES.poll();
        if (stage != null) {
            stage.run();
        }
    }

    public static void flushPendingGeneration() {
        while (!PENDING_STAGES.isEmpty()) {
            Runnable stage = PENDING_STAGES.poll();
            if (stage != null) {
                stage.run();
            }
        }
    }

    private static void enqueueSanctuaryStages(ServerLevel level, boolean includeSpikes) {
        PENDING_STAGES.clear();
        PENDING_STAGES.add(() -> {
            level.getWorldBorder().setCenter(0.0, 0.0);
            level.getWorldBorder().setSize(SANCTUARY_BORDER_SIZE);
            for (int cx = -2; cx <= 2; cx++) {
                for (int cz = -2; cz <= 2; cz++) {
                    level.getChunk(cx, cz);
                }
            }
            clearNonPlayerEntities(level);
        });
        PENDING_STAGES.add(() -> restoreBaselineTerrain(level));
        PENDING_STAGES.add(() -> placeUndergroundNest(level));
        PENDING_STAGES.add(() -> carveOrganicCavern(level));
        PENDING_STAGES.add(() -> buildHugeIgloo(level));
        PENDING_STAGES.add(() -> buildHiddenConnection(level));
        PENDING_STAGES.add(() -> buildFrozenGraves(level));
        if (includeSpikes) {
            PENDING_STAGES.add(() -> generateSurroundingIceSpikes(level));
        }
        PENDING_STAGES.add(() -> {
            clearNonPlayerEntities(level);
            spawnMarcusBoss(level);
            MarcusSanctuarySavedData data = MarcusSanctuarySavedData.get(level);
            data.setInitialized(true);
            data.setArenaDirty(false);
            MagicRealms.LOGGER.info("Reset Marcus Sanctuary dimension to initial state.");
        });
    }

    public static void buildSanctuary(ServerLevel level) {
        enqueueSanctuaryStages(level, false);
        flushPendingGeneration();
    }

    /**
     * Scatters vanilla Ice Spikes and snow/packed-ice patches around the igloo across the
     * surrounding snowy plains so the sanctuary horizon feels wild and glacial.
     */
    private static void generateSurroundingIceSpikes(ServerLevel level) {
        RandomSource rand = RandomSource.create(0x4D4152435553L);
        int spikesPlaced = 0;
        int attempts = 0;

        while (spikesPlaced < 65 && attempts < 320) {
            attempts++;
            double angle = rand.nextDouble() * Math.PI * 2.0;
            // Cluster closer to the igloo (29..85 blocks) inside the 200x200 Sanctuary
            double dist = 29.0 + Math.pow(rand.nextDouble(), 0.85) * 56.0;
            int x = (int) Math.round(Math.cos(angle) * dist);
            int z = (int) Math.round(Math.sin(angle) * dist);

            if (Math.abs(x) <= 27 && Math.abs(z) <= 27) continue;
            if (Math.abs(x) <= 6 && z >= 18 && z <= 38) continue;

            // Ensure chunk is loaded before placing
            level.getChunk(x >> 4, z >> 4);

            // Lay a small snow_block / packed_ice base so Feature.ICE_SPIKE can anchor naturally
            int baseRadius = 2 + rand.nextInt(2);
            for (int dx = -baseRadius; dx <= baseRadius; dx++) {
                for (int dz = -baseRadius; dz <= baseRadius; dz++) {
                    if (dx * dx + dz * dz <= baseRadius * baseRadius + 1) {
                        BlockPos groundPos = new BlockPos(x + dx, SURFACE_Y - 1, z + dz);
                        BlockState base = (dx == 0 && dz == 0) || rand.nextFloat() < 0.72f
                                ? Blocks.SNOW_BLOCK.defaultBlockState()
                                : Blocks.PACKED_ICE.defaultBlockState();
                        setBlockIfChanged(level, groundPos, base);
                    }
                }
            }

            BlockPos spikePos = new BlockPos(x, SURFACE_Y, z);
            if (!level.isEmptyBlock(spikePos)) {
                setBlockIfChanged(level, spikePos, Blocks.AIR.defaultBlockState());
            }

            var ctx = new FeaturePlaceContext<>(
                    Optional.empty(),
                    level,
                    level.getChunkSource().getGenerator(),
                    rand,
                    spikePos,
                    FeatureConfiguration.NONE
            );
            if (Feature.ICE_SPIKE.place(ctx)) {
                spikesPlaced++;
            }
        }
    }

    private static void spawnMarcusBoss(ServerLevel level) {
        for (MarcusEntity existing : level.getEntitiesOfClass(MarcusEntity.class, SANCTUARY_BOUNDS)) {
            existing.discard();
        }
        MarcusEntity marcus = new MarcusEntity(MREntityRegistry.MARCUS.get(), level);
        marcus.setPos(0.5, SURFACE_Y + 2.0, -17.6);
        marcus.setYRot(0.0f);
        marcus.setYHeadRot(0.0f);
        marcus.yBodyRot = 0.0f;
        marcus.setHealth(marcus.getMaxHealth());
        marcus.setIntroState(MarcusEntity.INTRO_SITTING);
        level.addFreshEntity(marcus);
    }

    private static void clearNonPlayerEntities(ServerLevel level) {
        List<Entity> toDiscard = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof Player)) {
                toDiscard.add(entity);
            }
        }
        for (Entity entity : toDiscard) {
            entity.discard();
        }
    }

    private static void restoreBaselineTerrain(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = ARENA_MIN_X; x <= ARENA_MAX_X; x++) {
            for (int z = ARENA_MIN_Z; z <= ARENA_MAX_Z; z++) {
                for (int y = ARENA_MIN_Y; y <= ARENA_MAX_Y; y++) {
                    pos.set(x, y, z);
                    BlockState state;
                    if (y <= 58) state = Blocks.STONE.defaultBlockState();
                    else if (y <= 62) state = Blocks.DIRT.defaultBlockState();
                    else if (y == 63) state = Blocks.GRASS_BLOCK.defaultBlockState();
                    else if (y == 64) state = Blocks.SNOW.defaultBlockState();
                    else state = Blocks.AIR.defaultBlockState();
                    setBlockIfChanged(level, pos, state);
                }
            }
        }
    }

    private static void placeUndergroundNest(ServerLevel level) {
        var structureManager = level.getStructureManager();
        RandomSource random = level.getRandom();
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(true);

        Optional<StructureTemplate> lowerOpt = structureManager.get(
                ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "ice_spider_den/cavern/cavern_opening_lower"));
        Optional<StructureTemplate> upperOpt = structureManager.get(
                ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "ice_spider_den/cavern/cavern_opening"));

        if (lowerOpt.isPresent()) {
            lowerOpt.get().placeInWorld(level, new BlockPos(-13, 20, -14), new BlockPos(-13, 20, -14), settings, random, Block.UPDATE_CLIENTS);
        }
        if (upperOpt.isPresent()) {
            upperOpt.get().placeInWorld(level, new BlockPos(-13, 24, -14), new BlockPos(-13, 24, -14), settings, random, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Carves an organic, irregular ice-lined cave around the underground nest so it does not look like a flat stone box.
     */
    private static void carveOrganicCavern(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -19; x <= 19; x++) {
            for (int z = -19; z <= 19; z++) {
                double angle = Math.atan2(z, x);
                double wallNoise = 1.8 * Math.sin(angle * 3.0) + 1.2 * Math.cos(angle * 5.0 + 0.7);
                double maxHoriz = 15.5 + wallNoise;
                double horizDist = Math.sqrt(x * x + z * z);

                int ceilingNoise = (int) Math.round(1.6 * Math.sin(x * 0.35) + 1.4 * Math.cos(z * 0.35));
                int maxCaveY = 39 + ceilingNoise;

                for (int y = 23; y <= 44; y++) {
                    double dy = Math.max(0.0, (y - 24.0) / Math.max(1.0, maxCaveY - 24.0));
                    double radialFactor = horizDist / maxHoriz;
                    double dome = radialFactor * radialFactor + dy * dy * 0.85;

                    pos.set(x, y, z);
                    if (dome <= 0.88) {
                        if (y >= 24) {
                            setBlockIfChanged(level, pos, Blocks.AIR.defaultBlockState());
                        }
                    } else if (dome <= 1.12) {
                        int hash = Math.abs(x * 73856093 ^ y * 19349663 ^ z * 83492791);
                        BlockState shell;
                        if (hash % 5 == 0) shell = Blocks.PACKED_ICE.defaultBlockState();
                        else if (hash % 11 == 0) shell = Blocks.BLUE_ICE.defaultBlockState();
                        else if (y <= 28 && hash % 4 == 0) shell = Blocks.DEEPSLATE.defaultBlockState();
                        else shell = Blocks.STONE.defaultBlockState();
                        setBlockIfChanged(level, pos, shell);
                    }
                }

                // Hanging ice stalactites from the organic cave ceiling
                if (horizDist >= 4.0 && horizDist <= maxHoriz - 2.0) {
                    int hash = Math.abs(x * 31 + z * 97);
                    if (hash % 19 == 0) {
                        for (int y = maxCaveY; y >= 24; y--) {
                            pos.set(x, y, z);
                            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.above()).isAir()) {
                                int len = 2 + (hash % 3);
                                for (int k = 0; k < len; k++) {
                                    BlockPos spikePos = new BlockPos(x, y - k, z);
                                    if (spikePos.getY() >= 29 && level.getBlockState(spikePos).isAir()) {
                                        setBlockIfChanged(level, spikePos, (k == len - 1) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                                    }
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private static void buildHugeIgloo(ServerLevel level) {
        final int radius = 22;
        final int domeHeight = 17;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // 1. Clear interior & build large snow/ice dome
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                double horizDist = Math.sqrt(x * x + z * z);

                // Floor (y = 63)
                if (horizDist <= radius) {
                    pos.set(x, 63, z);
                    boolean isRunner = Math.abs(x) <= 1 && z >= -16 && z <= 21;
                    boolean isBorder = horizDist >= radius - 1.5;
                    BlockState floor = isBorder ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                            : (isRunner ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                    setBlockIfChanged(level, pos, floor);

                    pos.set(x, 64, z);
                    setBlockIfChanged(level, pos, isRunner ? Blocks.RED_CARPET.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }

                // Dome shell
                for (int dy = 0; dy <= domeHeight; dy++) {
                    int y = SURFACE_Y + dy;
                    double ny = (double) dy / domeHeight;
                    double rx = (x * x) / (double) (radius * radius);
                    double rz = (z * z) / (double) (radius * radius);
                    double ellip = rx + rz + ny * ny;

                    if (ellip <= 1.0 && ellip >= 0.76) {
                        pos.set(x, y, z);
                        boolean isRib = (Math.abs(x) <= 1 || Math.abs(z) <= 1) && dy >= 2
                                && !(z <= -19 && Math.abs(x) <= 2 && dy <= 5);
                        BlockState wall;
                        if (dy <= 1 || (z <= -19 && Math.abs(x) <= 2 && dy <= 4)) {
                            wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        } else if (isRib) {
                            wall = Blocks.BLUE_ICE.defaultBlockState();
                        } else if ((x + z + dy) % 5 == 0) {
                            wall = Blocks.PACKED_ICE.defaultBlockState();
                        } else {
                            wall = Blocks.SNOW_BLOCK.defaultBlockState();
                        }
                        setBlockIfChanged(level, pos, wall);
                    } else if (ellip < 0.76 && dy >= 1) {
                        pos.set(x, y, z);
                        setBlockIfChanged(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 2. Grand South Entrance Tunnel (z = +20 .. +25)
        for (int z = 20; z <= 25; z++) {
            for (int x = -3; x <= 3; x++) {
                setBlockIfChanged(level, new BlockPos(x, 63, z), Math.abs(x) <= 1 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                for (int y = 64; y <= 68; y++) {
                    boolean isFrame = Math.abs(x) == 3 || y == 68;
                    BlockState state = isFrame
                            ? (y == 68 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState())
                            : Blocks.AIR.defaultBlockState();
                    setBlockIfChanged(level, new BlockPos(x, y, z), state);
                }
            }
        }
        placeBlock(level, -2, 64, 24, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, 2, 64, 24, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, -2, 64, 20, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, 2, 64, 20, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());

        // 3. Ice Throne at the far North wall of the igloo (z = -19..-18), concealing the trapdoor at (0, 64, -18)
        for (int x = -3; x <= 3; x++) {
            for (int z = -19; z <= -17; z++) {
                setBlockIfChanged(level, new BlockPos(x, 64, z), (Math.abs(x) <= 1 && z <= -17 && z >= -19) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
            }
        }
        // Throne seat (directly above the hidden trapdoor at 0, 64, -18), raised armrests, & peaked ice backrest
        placeBlock(level, 0, 65, -18, Blocks.BLUE_ICE.defaultBlockState());
        placeBlock(level, -1, 65, -18, Blocks.PACKED_ICE.defaultBlockState());
        placeBlock(level, 1, 65, -18, Blocks.PACKED_ICE.defaultBlockState());
        placeBlock(level, -1, 66, -18, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
        placeBlock(level, 1, 66, -18, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
        placeBlock(level, -1, 66, -19, Blocks.BLUE_ICE.defaultBlockState());
        placeBlock(level, 0, 66, -19, Blocks.BLUE_ICE.defaultBlockState());
        placeBlock(level, 1, 66, -19, Blocks.BLUE_ICE.defaultBlockState());
        placeBlock(level, 0, 67, -19, Blocks.BLUE_ICE.defaultBlockState());
        placeBlock(level, 0, 68, -19, Blocks.PACKED_ICE.defaultBlockState());
        placeBlock(level, -3, 65, -17, Blocks.SOUL_LANTERN.defaultBlockState());
        placeBlock(level, 3, 65, -17, Blocks.SOUL_LANTERN.defaultBlockState());

        // 4. West Bookshelf & Inscribing Study Wall (along x = -18)
        placeBlock(level, -18, 64, -4, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -18, 64, -3, BlockRegistry.WISEWOOD_CHISELLED_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -18, 64, -2, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -18, 65, -2, BlockRegistry.BOOK_STACK.get().defaultBlockState());
        BlockState inscriptionBase = BlockRegistry.INSCRIPTION_TABLE_BLOCK.get().defaultBlockState()
                .setValue(InscriptionTableBlock.FACING, Direction.EAST);
        placeBlock(level, -18, 64, -1, inscriptionBase.setValue(InscriptionTableBlock.PART, ChestType.RIGHT));
        placeBlock(level, -18, 64, 0, inscriptionBase.setValue(InscriptionTableBlock.PART, ChestType.LEFT));
        placeBlock(level, -18, 64, 1, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -18, 65, 1, BlockRegistry.BOOK_STACK.get().defaultBlockState());
        placeBlock(level, -18, 64, 2, BlockRegistry.WISEWOOD_CHISELLED_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -18, 64, 3, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, -17, 64, -6, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, -17, 64, 6, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());

        // 5. East Cauldron & Alchemy Wall (along x = +18)
        placeBlock(level, 18, 64, -3, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, 18, 65, -3, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 11));
        placeBlock(level, 18, 64, -2, BlockRegistry.WISEWOOD_CHISELLED_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, 18, 64, -1, Blocks.BREWING_STAND.defaultBlockState());
        BlockState fullBloodCauldron = BlockRegistry.BLOOD_CAULDRON_BLOCK.get().defaultBlockState()
                .setValue(LayeredCauldronBlock.LEVEL, 3);
        placeBlock(level, 18, 64, 0, fullBloodCauldron);
        placeBlock(level, 18, 64, 1, fullBloodCauldron);
        placeBlock(level, 18, 64, 2, BlockRegistry.WISEWOOD_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, 18, 65, 2, Blocks.WITHER_SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 13));
        placeBlock(level, 18, 64, 3, BlockRegistry.WISEWOOD_CHISELLED_BOOKSHELF.get().defaultBlockState());
        placeBlock(level, 17, 64, -5, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, 17, 64, 5, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());

        // 6. Hanging soul lanterns from dome ceiling (only place lantern if block above is solid/chain)
        int[][] lanternCoords = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}, {0, -9}, {0, 9}};
        for (int[] c : lanternCoords) {
            int lx = c[0], lz = c[1];
            for (int y = 79; y >= 74; y--) {
                BlockPos p = new BlockPos(lx, y, lz);
                if (level.getBlockState(p).isAir()) {
                    if (y == 74) {
                        if (!level.getBlockState(p.above()).isAir()) {
                            setBlockIfChanged(level, p, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                        }
                    } else {
                        setBlockIfChanged(level, p, Blocks.CHAIN.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void buildHiddenConnection(ServerLevel level) {
        // Hidden trapdoor concealed right behind the North Ice Throne at (0, 64, -18)
        for (int x = -1; x <= 1; x++) {
            for (int z = -19; z <= -17; z++) {
                for (int y = 24; y <= 63; y++) {
                    boolean isWall = (x == -1 || x == 1 || z == -19 || z == -17);
                    boolean isCavernExit = (x == 0 && z == -17 && y >= 24 && y <= 26);
                    if (isCavernExit) {
                        setBlockIfChanged(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                    } else if (isWall) {
                        setBlockIfChanged(level, new BlockPos(x, y, z), (y % 3 == 0) ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    } else {
                        setBlockIfChanged(level, new BlockPos(x, y, z), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
                    }
                }
            }
        }

        // Hidden iron trapdoor flush on the back of the North Ice Throne dais (unlocked with Key to the Den)
        setBlockIfChanged(level, new BlockPos(0, 64, -18), Blocks.IRON_TRAPDOOR.defaultBlockState()
                        .setValue(TrapDoorBlock.FACING, Direction.SOUTH)
                        .setValue(TrapDoorBlock.HALF, Half.TOP));

        // Ensure clear passage from bottom of shaft (0, 24..26, -17) into the cavern
        for (int z = -17; z <= -12; z++) {
            for (int y = 24; y <= 26; y++) {
                setBlockIfChanged(level, new BlockPos(0, y, z), Blocks.AIR.defaultBlockState());
            }
            setBlockIfChanged(level, new BlockPos(0, 23, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        setBlockIfChanged(level, new BlockPos(0, 23, -18), Blocks.DEEPSLATE_TILES.defaultBlockState());
    }

    private static void buildFrozenGraves(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // 1. Remove any spider eggs or spawners from the cavern template
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                for (int y = 20; y <= 42; y++) {
                    pos.set(x, y, z);
                    Block block = level.getBlockState(pos).getBlock();
                    if (block == BlockRegistry.ICE_SPIDER_EGG.get() || block == Blocks.SPAWNER) {
                        setBlockIfChanged(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 2. Collect tomb & altar positions to bias Blood Ice around the graves while varying with normal ice
        int[][] tombAnchors = {
                {0, 0},
                {0, -6}, {0, -7},
                {-3, -5}, {-3, -6}, {3, -5}, {3, -6},
                {-4, -2}, {-5, -2}, {4, -2}, {5, -2},
                {-4, 2}, {-5, 2}, {4, 2}, {5, 2},
                {-3, 5}, {-3, 6}, {0, 5}, {0, 6}, {3, 5}, {3, 6},
                {-7, -4}, {-8, -4}, {7, -4}, {8, -4},
                {-7, 0}, {-8, 0}, {7, 0}, {8, 0},
                {-7, 4}, {-8, 4}, {7, 4}, {8, 4},
                {-5, 7}, {-5, 8}, {5, 7}, {5, 8}
        };

        // Transform cavern floor into a varied mix of Packed/Blue Ice and Blood Ice biased around the tombs
        BlockState redIce = MRBlocks.RED_ICE.get().defaultBlockState();
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double dist = Math.sqrt(x * x + z * z);
                if (dist <= 13.0) {
                    double minTombDist = Double.MAX_VALUE;
                    for (int[] t : tombAnchors) {
                        double d = Math.hypot(x - t[0], z - t[1]);
                        if (d < minTombDist) minTombDist = d;
                    }

                    int hash = Math.abs(x * 73856093 ^ z * 83492791);
                    int roll = hash % 100;
                    int redChance = minTombDist <= 1.6 ? 80 : (minTombDist <= 3.0 ? 45 : 15);

                    BlockState topIce;
                    if (roll < redChance) {
                        topIce = redIce;
                    } else if (hash % 7 == 0) {
                        topIce = Blocks.BLUE_ICE.defaultBlockState();
                    } else {
                        topIce = Blocks.PACKED_ICE.defaultBlockState();
                    }

                    BlockState subIce = (roll < redChance + 15) ? redIce : Blocks.PACKED_ICE.defaultBlockState();

                    setBlockIfChanged(level, new BlockPos(x, 21, z), Blocks.DEEPSLATE.defaultBlockState());
                    setBlockIfChanged(level, new BlockPos(x, 22, z), subIce);
                    setBlockIfChanged(level, new BlockPos(x, 23, z), topIce);

                    for (int y = 24; y <= 29; y++) {
                        pos.set(x, y, z);
                        if (!level.getBlockState(pos).isAir()) {
                            setBlockIfChanged(level, pos, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        // 3. Single Central Altar of Frozen Blood (0, 24, 0)
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                setBlockIfChanged(level, new BlockPos(x, 24, z), (x == 0 && z == 0) ? redIce : Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        placeIcePedestal(level, 0, 25, 0, Direction.SOUTH);
        placeBlock(level, -2, 24, 0, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());
        placeBlock(level, 2, 24, 0, BlockRegistry.BRAZIER_SOUL.get().defaultBlockState());

        // 4. Headless Ice Tombs & Lila's Hatted Ice Tomb embedded at ground level (y = 23) around the altar
        // Lila's Hat Tomb at the North focal point facing South toward the altar
        placeIceTomb(level, 0, 23, -6, Direction.SOUTH, true);

        // Inner ring of skeleton tombs surrounding the altar
        placeIceTomb(level, -3, 23, -5, Direction.SOUTH, false);
        placeIceTomb(level, 3, 23, -5, Direction.SOUTH, false);
        placeIceTomb(level, -4, 23, -2, Direction.EAST, false);
        placeIceTomb(level, 4, 23, -2, Direction.WEST, false);
        placeIceTomb(level, -4, 23, 2, Direction.EAST, false);
        placeIceTomb(level, 4, 23, 2, Direction.WEST, false);
        placeIceTomb(level, -3, 23, 5, Direction.NORTH, false);
        placeIceTomb(level, 0, 23, 5, Direction.NORTH, false);
        placeIceTomb(level, 3, 23, 5, Direction.NORTH, false);

        // Outer ring of skeleton tombs across the Blood Ice lake
        placeIceTomb(level, -7, 23, -4, Direction.EAST, false);
        placeIceTomb(level, 7, 23, -4, Direction.WEST, false);
        placeIceTomb(level, -7, 23, 0, Direction.EAST, false);
        placeIceTomb(level, 7, 23, 0, Direction.WEST, false);
        placeIceTomb(level, -7, 23, 4, Direction.EAST, false);
        placeIceTomb(level, 7, 23, 4, Direction.WEST, false);
        placeIceTomb(level, -5, 23, 7, Direction.NORTH, false);
        placeIceTomb(level, 5, 23, 7, Direction.NORTH, false);

        // 5. Butchered spider remains & frost around outer edges
        int[][] remains = {{-9, -2}, {9, -2}, {-9, 2}, {9, 2}, {-2, 9}, {2, 9}};
        for (int[] r : remains) {
            setBlockIfChanged(level, new BlockPos(r[0], 24, r[1]), Blocks.BONE_BLOCK.defaultBlockState());
            setBlockIfChanged(level, new BlockPos(r[0], 25, r[1]), Blocks.COBWEB.defaultBlockState());
        }
    }

    private static void setBlockIfChanged(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }

    private static void placeBlock(ServerLevel level, int x, int y, int z, BlockState state) {
        setBlockIfChanged(level, new BlockPos(x, y, z), state);
    }

    private static void placeIcePedestal(ServerLevel level, int x, int y, int z, Direction facing) {
        setBlockIfChanged(level, new BlockPos(x, y, z), MRBlocks.ICE_PEDESTAL.get().defaultBlockState().setValue(IcePedestalBlock.FACING, facing));
    }

    private static void placeIceTomb(ServerLevel level, int footX, int y, int footZ, Direction facing, boolean withHat) {
        Block tombBlock = withHat ? MRBlocks.ICE_TOMB_WITH_HAT.get() : MRBlocks.ICE_TOMB.get();
        BlockPos footPos = new BlockPos(footX, y, footZ);
        BlockPos headPos = footPos.relative(facing.getOpposite());
        BlockState base = tombBlock.defaultBlockState().setValue(IceTombBlock.FACING, facing);
        setBlockIfChanged(level, footPos, base.setValue(IceTombBlock.PART, BedPart.FOOT));
        setBlockIfChanged(level, headPos, base.setValue(IceTombBlock.PART, BedPart.HEAD));
    }
}
