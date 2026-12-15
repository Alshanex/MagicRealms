package net.alshanex.magic_realms.spells;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.events.SpellSummonEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerRecasts;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.capabilities.magic.SummonedEntitiesCastData;
import net.alshanex.magic_realms.MagicRealms;
import net.alshanex.magic_realms.data.ChimeraBlueprint;
import net.alshanex.magic_realms.entity.chimera.ChimeraEntity;
import net.alshanex.magic_realms.item.MarcusSpellbookItem;
import net.alshanex.magic_realms.registry.MRDataComponentRegistry;
import net.alshanex.magic_realms.registry.MREntityRegistry;
import net.alshanex.magic_realms.util.chimera.ChimeraAssembly;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nullable;
import java.util.Optional;

import static net.alshanex.magic_realms.setup.KeyMappings.OPEN_ASSEMBLY;

public class SummonChimeraSpell extends AbstractSpell {
    private final ResourceLocation spellId = ResourceLocation.fromNamespaceAndPath(MagicRealms.MODID, "summon_chimera");

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(60)
            .build();

    public SummonChimeraSpell() {
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 20;
        this.baseManaCost = 80;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.EVOKER_PREPARE_SUMMON);
    }

    @Override
    public int getRecastCount(int spellLevel, @Nullable LivingEntity entity) {
        return 2;
    }

    @Override
    public void onRecastFinished(ServerPlayer serverPlayer, RecastInstance recastInstance, RecastResult recastResult, ICastDataSerializable castDataSerializable) {
        if (SummonManager.recastFinishedHelper(serverPlayer, recastInstance, recastResult, castDataSerializable)) {
            super.onRecastFinished(serverPlayer, recastInstance, recastResult, castDataSerializable);
        }
    }

    @Override
    public ICastDataSerializable getEmptyCastData() {
        return new SummonedEntitiesCastData();
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity instanceof Player player) {
            ChimeraBlueprint blueprint = findBlueprint(player);
            if (blueprint == null || !blueprint.isComplete()) {
                if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.displayClientMessage(
                            Component.translatable("item.magic_realms.catalyst.no_blueprint", OPEN_ASSEMBLY.getKey().getDisplayName())
                                    .withStyle(ChatFormatting.RED),
                            true
                    );
                }
                return false;
            }
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        PlayerRecasts recasts = playerMagicData.getPlayerRecasts();
        if (!recasts.hasRecastForSpell(this) && entity instanceof Player player) {
            ChimeraBlueprint blueprint = findBlueprint(player);
            if (blueprint != null && blueprint.isComplete()) {
                SummonedEntitiesCastData summonedEntitiesCastData = new SummonedEntitiesCastData();
                int summonTime = 20 * 60 * 10;

                ChimeraAssembly assembly = blueprint.assembly().orElseThrow();
                ChimeraEntity chimera = new ChimeraEntity(MREntityRegistry.CHIMERA_ENTITY.get(), level);

                Vec3 lookVec = player.getLookAngle();
                Vec3 spawnPos = player.position().add(lookVec.x * 2, 0, lookVec.z * 2);
                chimera.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                chimera.setAssembly(assembly);

                blueprint.customName().ifPresent(name -> {
                    if (!name.isBlank()) {
                        chimera.setCustomName(Component.literal(name));
                    }
                });

                chimera.triggerSpawnAnimation();
                chimera.setHealth(chimera.getMaxHealth());

                var creature = NeoForge.EVENT_BUS.post(new SpellSummonEvent<>(entity, chimera, this.spellId, spellLevel)).getCreature();
                level.addFreshEntity(creature);
                SummonManager.initSummon(entity, creature, summonTime, summonedEntitiesCastData);

                level.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z,
                        SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8f, 0.9f);

                RecastInstance recastInstance = new RecastInstance(
                        this.getSpellId(), spellLevel, getRecastCount(spellLevel, entity), summonTime, castSource, summonedEntitiesCastData
                );
                recasts.addRecast(recastInstance, playerMagicData);
            }
        }

        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Nullable
    private static ChimeraBlueprint findBlueprint(Player player) {
        ItemStack equipped = Utils.getPlayerSpellbookStack(player);
        if (equipped != null && equipped.getItem() instanceof MarcusSpellbookItem) {
            ChimeraBlueprint bp = equipped.get(MRDataComponentRegistry.CHIMERA_BLUEPRINT.get());
            if (bp != null && bp.isComplete()) return bp;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof MarcusSpellbookItem) {
            ChimeraBlueprint bp = main.get(MRDataComponentRegistry.CHIMERA_BLUEPRINT.get());
            if (bp != null && bp.isComplete()) return bp;
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof MarcusSpellbookItem) {
            ChimeraBlueprint bp = off.get(MRDataComponentRegistry.CHIMERA_BLUEPRINT.get());
            if (bp != null && bp.isComplete()) return bp;
        }
        return null;
    }

    @Override
    public boolean allowCrafting() {
        return false;
    }

    @Override
    public boolean allowLooting() {
        return false;
    }
}
