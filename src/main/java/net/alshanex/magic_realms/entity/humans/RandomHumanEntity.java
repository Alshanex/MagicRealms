package net.alshanex.magic_realms.entity.humans;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ContractData;
import net.alshanex.magic_realms.data.GodsReputationData;
import net.alshanex.magic_realms.network.SyncPresetNamePacket;
import net.alshanex.magic_realms.registry.MRDataAttachments;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.Config;
import net.alshanex.magic_realms.util.humans.combat.CombatClass;
import net.alshanex.magic_realms.util.humans.combat.CombatClasses;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.ChatFaceCompositeCache;
import net.alshanex.magic_realms.util.humans.mercenaries.skins_management.*;
import net.alshanex.magic_realms.util.humans.mercenaries.AdvancedNameManager;
import net.alshanex.magic_realms.util.humans.mercenaries.Gender;
import net.alshanex.magic_realms.util.humans.mercenaries.chat.IChatFaceProvider;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.FixedPersonalityCatalogHolder;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.FixedPersonalityDef;
import net.alshanex.magic_realms.util.humans.mercenaries.personality_management.PersonalityInitializer;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfile;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfileApplier;
import net.alshanex.magic_realms.util.humans.profiles.MercenaryProfileCatalogHolder;
import net.alshanex.magic_realms.util.reputation.GodsReputationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

public class RandomHumanEntity extends AbstractMercenaryEntity implements IChatFaceProvider {

    private static final EntityDataAccessor<CompoundTag> TEXTURE_METADATA =
            SynchedEntityData.defineId(RandomHumanEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<String> PROFILE_ID =
            SynchedEntityData.defineId(RandomHumanEntity.class, EntityDataSerializers.STRING);

    private TextureComponents textureComponents;
    private boolean appearanceGenerated = false;
    private boolean clientTexturesGenerated = false;
    @Nullable
    private String pendingProfileId;
    private int raidId = -1;
    @Nullable
    private BlockPos raidCenter = null;

    public RandomHumanEntity(EntityType<? extends AbstractSpellCastingMob> entityType, Level level) {
        super(entityType, level);
    }

    public RandomHumanEntity(Level level, LivingEntity owner) {
        this(MREntityRegistry.HUMAN.get(), level);
        setSummoner(owner);
    }

    public RandomHumanEntity(Level level, String profileId) {
        this(MREntityRegistry.HUMAN.get(), level);
        this.pendingProfileId = profileId;
    }

    public String getProfileId() {
        return this.entityData.get(PROFILE_ID);
    }

    public void setProfileId(String profileId) {
        this.entityData.set(PROFILE_ID, profileId == null ? "" : profileId);
    }

    public boolean hasProfile() {
        String id = getProfileId();
        return id != null && !id.isEmpty();
    }

    @Nullable
    public MercenaryProfile getProfile() {
        if (!hasProfile()) return null;
        return MercenaryProfileApplier.resolve(getProfileId(), this.level().isClientSide());
    }

    public void setPendingProfileId(@Nullable String profileId) {
        this.pendingProfileId = profileId;
    }

    @Override
    public boolean isContractable() {
        if (isInRaid()) return false;
        MercenaryProfile profile = resolveProfile();
        return profile == null || (profile.contractable() && !profile.isMiniBoss());
    }

    @Override
    public boolean isInRaid() {
        return this.raidId >= 0 && this.raidCenter != null;
    }

    public void joinRaid(int raidId, BlockPos center) {
        this.raidId = raidId;
        this.raidCenter = center.immutable();
    }

    public void leaveRaid() {
        this.raidId = -1;
        this.raidCenter = null;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(5, new MoveTowardsRaidGoal(this));
        this.targetSelector.addGoal(6, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::shouldAttackPlayer));
        this.targetSelector.addGoal(7, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, false, false, this::shouldAttackInRaid));
        this.targetSelector.addGoal(7, new NearestAttackableTargetGoal<>(this, IronGolem.class, 10, false, false, this::shouldAttackInRaid));
        this.targetSelector.addGoal(8, new NearestAttackableTargetGoal<>(this, AbstractMercenaryEntity.class, 10, false, false,
                t -> t != this && shouldAttackInRaid(t)));
    }

    private boolean shouldAttackInRaid(LivingEntity target) {
        return this.getSummonerUUID() == null && this.isInRaid() && !this.isAlliedTo(target);
    }

    private boolean shouldAttackPlayer(LivingEntity target) {
        if (this.getSummonerUUID() != null) return false;
        if (!(target instanceof Player player)) return false;
        if (this.isAlliedTo(player)) return false;

        if (this.isInRaid()) {
            return GodsReputationManager.getFaction(player) != GodsReputationData.GodFaction.ERADICATORS;
        }
        if (this.isInsideTavern()) return false;

        GodsReputationData.GodFaction mercFaction = getFaction();
        if (mercFaction == GodsReputationData.GodFaction.NEUTRAL) return false;

        MercenaryProfile profile = resolveProfile();
        int threshold = (profile != null && profile.hostileThreshold().isPresent())
                ? profile.hostileThreshold().get()
                : 60;
        int playerRep = GodsReputationManager.getReputation(player);
        if (mercFaction == GodsReputationData.GodFaction.PRESERVATIONISTS) {
            return playerRep <= -threshold;
        }
        return playerRep >= threshold;
    }

    private static final class MoveTowardsRaidGoal extends Goal {
        private final RandomHumanEntity merc;
        private int recalcTicks = 0;

        private MoveTowardsRaidGoal(RandomHumanEntity merc) {
            this.merc = merc;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return merc.isInRaid() && merc.getTarget() == null && merc.raidCenter != null;
        }

        @Override
        public void tick() {
            if (merc.raidCenter == null) return;
            if (--recalcTicks <= 0) {
                recalcTicks = 15;
                List<AbstractVillager> villagers = merc.level().getEntitiesOfClass(
                        AbstractVillager.class,
                        new AABB(merc.raidCenter).inflate(64.0),
                        v -> v.isAlive() && merc.shouldAttackInRaid(v)
                );
                AbstractVillager nearest = null;
                double bestDist = Double.MAX_VALUE;
                for (AbstractVillager v : villagers) {
                    double d = merc.distanceToSqr(v);
                    if (d < bestDist) {
                        bestDist = d;
                        nearest = v;
                    }
                }
                if (nearest != null) {
                    merc.setTarget(nearest);
                    merc.getNavigation().moveTo(nearest, 1.15);
                    return;
                }
                if (merc.distanceToSqr(Vec3.atBottomCenterOf(merc.raidCenter)) > 100.0) {
                    Vec3 pos = DefaultRandomPos.getPosTowards(merc, 16, 7, Vec3.atBottomCenterOf(merc.raidCenter), Math.PI / 2.0);
                    if (pos != null) {
                        merc.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.05);
                    }
                }
            }
        }
    }

    @Override
    protected void initializeAppearance(RandomSource randomSource) {
        if (appearanceGenerated) return;

        MercenaryProfile profile = resolvePendingProfile();
        if (profile != null && profile.faction().isPresent()) {
            setFaction(profile.faction().get());
        } else if (getFaction() == GodsReputationData.GodFaction.NEUTRAL) {
            setFaction(randomSource.nextBoolean()
                    ? GodsReputationData.GodFaction.PRESERVATIONISTS
                    : GodsReputationData.GodFaction.ERADICATORS);
        }

        RandomSource deterministicRandom = getDeterministicRandom();

        Gender gender = chooseGender(deterministicRandom);
        CombatClass combatClass = chooseCombatClass(gender, deterministicRandom);
        String name = chooseName(gender, deterministicRandom);

        setGender(gender);
        setCombatClass(combatClass);
        setEntityName(name);

        CompoundTag textureMetadata = generateTextureMetadata(gender, combatClass, deterministicRandom);
        if (profile != null && profile.texture().isPresent()) {
            textureMetadata.putBoolean("usePreset", true);
            textureMetadata.putString("presetTexture", normalizeTexturePath(profile.texture().get()));
            textureMetadata.remove("skinTexture");
            textureMetadata.remove("clothesTexture");
            textureMetadata.remove("eyesTexture");
            textureMetadata.remove("hairTexture");
        }
        setTextureMetadata(textureMetadata);

        this.appearanceGenerated = true;
    }

    private static String normalizeTexturePath(ResourceLocation loc) {
        String path = loc.getPath();
        if (path.startsWith("textures/")) path = path.substring("textures/".length());
        if (path.endsWith(".png")) path = path.substring(0, path.length() - ".png".length());
        return loc.getNamespace() + ":" + path;
    }

    protected Gender chooseGender(RandomSource rng) {
        MercenaryProfile profile = resolveProfile();
        if (profile != null && profile.gender().isPresent()) {
            return profile.gender().get();
        }
        return Gender.values()[rng.nextInt(Gender.values().length)];
    }

    protected CombatClass chooseCombatClass(Gender gender, RandomSource rng) {
        MercenaryProfile profile = resolveProfile();
        if (profile != null) {
            CombatClass c = profile.combatClass().orElse(null);
            if (c != null) return c;
        }
        return CombatClasses.pickRandom(rng);
    }

    protected String chooseName(Gender gender, RandomSource rng) {
        MercenaryProfile profile = resolveProfile();
        if (profile != null && profile.overrideName().isPresent() && !profile.overrideName().get().isEmpty()) {
            return profile.overrideName().get();
        }
        return AdvancedNameManager.getRandomName(gender, rng);
    }

    private CompoundTag generateTextureMetadata(Gender gender, CombatClass combatClass, RandomSource random) {
        CompoundTag metadata = new CompoundTag();
        metadata.putString("gender", gender.getName());
        metadata.putString("entityClass", combatClass.skinCategory());

        SkinCatalog catalog = SkinCatalogHolder.server();
        boolean wantsPreset = random.nextDouble() < Config.customTextureChance;
        boolean usePreset = wantsPreset && catalog.hasPresets(gender);
        metadata.putBoolean("usePreset", usePreset);

        if (usePreset) {
            SkinPreset preset = catalog.pickPreset(gender, random);
            metadata.putString("presetTexture", preset.texture().toString());

            // If the preset specifies a fixed personality, write its id so PersonalityInitializer can apply it on the server. We also
            // copy the personality's override_entity_name into "presetName" ONLY when the preset itself didn't specify a display_name -
            // that way the existing client-side name-sync flow propagates the chosen name without any new packet plumbing.
            preset.fixedPersonalityId().ifPresent(fpId -> {
                metadata.putString("presetFixedPersonalityId", fpId);
                if (preset.displayName().isEmpty()) {
                    FixedPersonalityDef def = FixedPersonalityCatalogHolder.server().byId(fpId);
                    if (def != null) {
                        def.overrideEntityName().ifPresent(name -> {
                            if (!name.isEmpty()) metadata.putString("presetName", name);
                        });
                    }
                }
            });

            // The preset's own display_name still wins if both are present.
            preset.displayName().ifPresent(n -> metadata.putString("presetName", n));
        } else {
            SkinPart skin = catalog.pickPart(SkinCategory.SKIN, gender, combatClass, random);
            SkinPart clothes = catalog.pickPart(SkinCategory.CLOTHES, gender, combatClass, random);
            SkinPart eyes = catalog.pickPart(SkinCategory.EYES, gender, combatClass, random);
            SkinPart hair = catalog.pickPart(SkinCategory.HAIR, gender, combatClass, random);

            if (skin != null) metadata.putString("skinTexture", skin.texture().toString());
            if (clothes != null) metadata.putString("clothesTexture", clothes.texture().toString());
            if (eyes != null) metadata.putString("eyesTexture", eyes.texture().toString());
            if (hair != null) metadata.putString("hairTexture", hair.texture().toString());

            if (skin == null || clothes == null || eyes == null || hair == null) {
                MagicRealms.LOGGER.warn("Skin catalog missing parts for {} {} — entity will render partially defaulted",
                        gender.getName(), combatClass.id());
            }
        }
        return metadata;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();

        if (this.level().isClientSide() && isInitialized() && !clientTexturesGenerated) {
            // Schedule texture generation for next tick to ensure textures are loaded
            Minecraft.getInstance().execute(this::generateTexturesFromMetadata);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void generateTexturesFromMetadata() {
        if (!this.level().isClientSide()) return;

        CompoundTag metadata = getTextureMetadata();
        if (metadata.isEmpty()) {
            MagicRealms.LOGGER.warn("No texture metadata found for entity {}", getEntityName());
            return;
        }

        try {
            if (metadata.getBoolean("usePreset")) {
                String tex = metadata.getString("presetTexture");
                String name = metadata.contains("presetName") ? metadata.getString("presetName") : null;
                this.textureComponents = new TextureComponents(tex, null, null, null, name, true);

                if (name != null && !name.equals(getEntityName())) {
                    setEntityName(name);
                    syncPresetNameToServer(name);
                }
            } else {
                this.textureComponents = new TextureComponents(
                        metadata.contains("skinTexture") ? metadata.getString("skinTexture") : null,
                        metadata.contains("clothesTexture") ? metadata.getString("clothesTexture") : null,
                        metadata.contains("eyesTexture") ? metadata.getString("eyesTexture") : null,
                        metadata.contains("hairTexture") ? metadata.getString("hairTexture") : null,
                        null, false);
            }
            clientTexturesGenerated = true;
        } catch (Exception e) {
            MagicRealms.LOGGER.error("Failed to generate textures from metadata for {}", getEntityName(), e);
            this.textureComponents = new TextureComponents(null, null, null, null, null, false);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void syncPresetNameToServer(String presetName) {
        try {
            PacketDistributor.sendToServer(new SyncPresetNamePacket(this.getUUID(), presetName));
        } catch (Exception e) {
            MagicRealms.LOGGER.error("Failed to sync preset name to server", e);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(TEXTURE_METADATA) && this.level().isClientSide()) {
            onTextureMetadataUpdatedClient();
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void onTextureMetadataUpdatedClient() {
        if (this.textureComponents != null && !this.textureComponents.isPresetTexture()) {
            ChatFaceCompositeCache.clearFor(this.textureComponents);
        }
        this.clientTexturesGenerated = false;
        Minecraft.getInstance().execute(this::generateTexturesFromMetadata);
    }

    // Getters/setters for texture metadata
    public CompoundTag getTextureMetadata() {
        return entityData.get(TEXTURE_METADATA);
    }

    public void setTextureMetadata(CompoundTag metadata) {
        entityData.set(TEXTURE_METADATA, metadata);
    }

    public TextureComponents getTextureComponents() {
        return textureComponents;
    }

    @Override
    protected void handlePostSpawnInitialization() {
        // Fallback for entities that never went through finalizeSpawn; finalizeSpawn has already rolled star level and appearance before calling this.
        if (!isInitialized()) {
            RandomSource randomSource = this.getRandom();
            if (!appearanceGenerated) {
                initializeStarLevel(randomSource);
                initializeAppearance(randomSource);
            }
            setInitialized(true);
        }

        if (!this.level().isClientSide) {
            MercenaryProfile profile = resolveProfile();
            if (profile != null) {
                MercenaryProfileApplier.applyPostInit(this, profile);
                this.updateCustomNameWithStars();
            }
            this.level().getServer().execute(() -> {
                if (this.isAlive() && !this.isRemoved()) {
                    this.refreshDisplayName();
                }
            });
        }
    }

    @Override
    public boolean isExclusiveMercenary() {
        MercenaryProfile profile = resolveProfile();
        return profile != null && profile.exclusive();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ResourceLocation getChatFaceTextureCS() {
        if (!this.level().isClientSide()) return null;
        TextureComponents tc = getTextureComponents();
        if (tc == null) return null;

        // Preset textures: use the preset PNG directly with default 64x64 UV slices.
        if (tc.isPresetTexture()) {
            String tex = tc.getSkinTexture();
            if (tex == null) return null;
            try {
                ResourceLocation parsed = ResourceLocation.parse(tex);
                return ResourceLocation.fromNamespaceAndPath(
                        parsed.getNamespace(), "textures/" + parsed.getPath() + ".png");
            } catch (Exception e) {
                return null;
            }
        }

        return ChatFaceCompositeCache.getOrBuild(tc);
    }

    @Override
    public IChatFaceProvider.UVSlice getChatFaceUV() {
        TextureComponents tc = getTextureComponents();
        if (tc != null && !tc.isPresetTexture()) {
            // Mini-atlas layout: face at (0,0) 8x8 within 16x8 atlas
            return new IChatFaceProvider.UVSlice(0, 0, 8, 8, 16, 8);
        }
        return IChatFaceProvider.DEFAULT_FACE_SLICE;
    }

    @Override
    public IChatFaceProvider.UVSlice getChatFaceHatUV() {
        TextureComponents tc = getTextureComponents();
        if (tc != null && !tc.isPresetTexture()) {
            // Mini-atlas layout: hat at (8,0) 8x8 within 16x8 atlas
            return new IChatFaceProvider.UVSlice(8, 0, 8, 8, 16, 8);
        }
        return IChatFaceProvider.DEFAULT_HAT_SLICE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        super.defineSynchedData(pBuilder);
        pBuilder.define(TEXTURE_METADATA, new CompoundTag());
        pBuilder.define(PROFILE_ID, "");
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.FAIL;
        if (!isContractable() || isInRaid()) return InteractionResult.FAIL;
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleContractInteraction(Player player, ContractData contractData, ItemStack heldItem) {
        if (!isContractable() || isInRaid()) return;
        super.handleContractInteraction(player, contractData, heldItem);
    }

    @Override
    protected void initializeClassSpecifics(RandomSource randomSource) {
        MercenaryProfile profile = resolveProfile();
        super.initializeClassSpecifics(randomSource);
        if (profile != null) {
            MercenaryProfileApplier.applyClassSpecifics(this, profile, randomSource);
        }
    }

    @Override
    protected void initializeDefaultEquipment() {
        super.initializeDefaultEquipment();
        MercenaryProfile profile = resolveProfile();
        if (profile != null) {
            MercenaryProfileApplier.applyEquipment(this, profile);
        }
    }

    @Override
    protected List<AbstractSpell> generateSpellsForEntity(RandomSource randomSource) {
        MercenaryProfile profile = resolveProfile();
        if (profile != null) {
            List<AbstractSpell> override = MercenaryProfileApplier.resolveSpells(this, profile, randomSource);
            if (override != null) return override;
        }
        return super.generateSpellsForEntity(randomSource);
    }

    @Override
    protected void initializePersonality(RandomSource randomSource) {
        MercenaryProfile profile = resolveProfile();
        if (profile != null && profile.fixedPersonalityId().isPresent()) {
            String fpId = profile.fixedPersonalityId().get();
            FixedPersonalityDef def = FixedPersonalityCatalogHolder.server().byId(fpId);
            if (def != null) {
                PersonalityInitializer.FixedPersonality fixed = def.toRuntime();
                this.getData(MRDataAttachments.PERSONALITY).initialize(
                        fixed.archetypeId(), fixed.hobbyId(), fixed.quirks());
                if (def.overrideEntityName().isPresent() && !def.overrideEntityName().get().isEmpty()) {
                    this.setEntityName(def.overrideEntityName().get());
                }
                return;
            } else {
                MagicRealms.LOGGER.warn("Mercenary profile {} references unknown fixed_personality_id {}",
                        profile.id(), fpId);
            }
        }
        super.initializePersonality(randomSource);
    }

    @Override
    protected @NotNull ResourceKey<LootTable> getDefaultLootTable() {
        MercenaryProfile profile = resolveProfile();
        if (profile != null) {
            ResourceKey<LootTable> key = profile.lootTableKey().orElse(null);
            if (key != null) return key;
        }
        return super.getDefaultLootTable();
    }

    @Override
    public boolean isAlliedTo(Entity pEntity) {
        if (super.isAlliedTo(pEntity)) return true;
        if (this.getSummonerUUID() != null) return false;
        if (this.isInRaid() && pEntity instanceof Raider) return true;
        if (pEntity instanceof RandomHumanEntity other && other.getSummonerUUID() == null) {
            GodsReputationData.GodFaction f = getFaction();
            return f != GodsReputationData.GodFaction.NEUTRAL && f == other.getFaction();
        }
        return false;
    }

    @Nullable
    private MercenaryProfile resolvePendingProfile() {
        if (this.level().isClientSide()) return null;
        if (pendingProfileId != null && !pendingProfileId.isEmpty()) {
            setProfileId(pendingProfileId);
            MercenaryProfile profile = MercenaryProfileCatalogHolder.server().byId(pendingProfileId);
            if (profile == null) {
                MagicRealms.LOGGER.warn("Mercenary spawned with unknown profile id '{}'; falling back to random.",
                        pendingProfileId);
            }
            pendingProfileId = null;
            return profile;
        }
        if (hasProfile()) {
            return MercenaryProfileCatalogHolder.server().byId(getProfileId());
        }
        return null;
    }

    @Nullable
    private MercenaryProfile resolveProfile() {
        if (this.level().isClientSide()) return null;
        if (hasProfile()) {
            return MercenaryProfileCatalogHolder.server().byId(getProfileId());
        }
        if (pendingProfileId != null && !pendingProfileId.isEmpty()) {
            return MercenaryProfileCatalogHolder.server().byId(pendingProfileId);
        }
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("AppearanceGenerated", this.appearanceGenerated);

        String profileId = getProfileId();
        if (profileId != null && !profileId.isEmpty()) {
            compound.putString("MercenaryProfileId", profileId);
        }
        if (this.raidId >= 0 && this.raidCenter != null) {
            compound.putInt("RaidId", this.raidId);
            compound.putInt("RaidCenterX", this.raidCenter.getX());
            compound.putInt("RaidCenterY", this.raidCenter.getY());
            compound.putInt("RaidCenterZ", this.raidCenter.getZ());
        }

        CompoundTag metadata = getTextureMetadata();
        if (!metadata.isEmpty()) {
            compound.put("TextureMetadata", metadata);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.appearanceGenerated = compound.getBoolean("AppearanceGenerated");
        this.clientTexturesGenerated = false;

        if (compound.contains("RaidId") && compound.contains("RaidCenterX")) {
            this.raidId = compound.getInt("RaidId");
            this.raidCenter = new BlockPos(
                    compound.getInt("RaidCenterX"),
                    compound.getInt("RaidCenterY"),
                    compound.getInt("RaidCenterZ")
            );
        }
        if (compound.contains("MercenaryProfileId")) {
            String saved = compound.getString("MercenaryProfileId");
            if (!saved.isEmpty()) {
                setProfileId(saved);
                this.pendingProfileId = null;
                if (this.isInitialized() && !this.level().isClientSide()) {
                    MercenaryProfile profile = MercenaryProfileCatalogHolder.server().byId(saved);
                    if (profile != null) {
                        MercenaryProfileApplier.applyPostInit(this, profile);
                    }
                }
            }
        }

        if (compound.contains("TextureMetadata")) {
            CompoundTag metadata = compound.getCompound("TextureMetadata");

            boolean isLegacy = !metadata.contains("presetTexture")
                    && !metadata.contains("skinTexture")
                    && (metadata.contains("skinIndex") || metadata.contains("presetIndex"));

            if (isLegacy && !this.level().isClientSide()) {
                SkinCatalog catalog = SkinCatalogHolder.server();
                if (catalog.allParts().isEmpty() && catalog.allPresets().isEmpty()) {
                    MagicRealms.LOGGER.warn("Skipping texture migration for {} — catalog empty, will retry next load", getUUID());
                    // leave old metadata in place; it'll try again next time
                } else {
                    Gender gender = Gender.valueOf(metadata.getString("gender").toUpperCase());
                    CombatClass cls = CombatClasses.resolve(metadata.getString("entityClass"));
                    if (cls == null) cls = CombatClasses.getOrFallback(null);
                    RandomSource migrationRng = RandomSource.create(this.getUUID().getMostSignificantBits() ^ this.getUUID().getLeastSignificantBits());
                    metadata = generateTextureMetadata(gender, cls, migrationRng);
                }
            }
            setTextureMetadata(metadata);
        }
    }
}