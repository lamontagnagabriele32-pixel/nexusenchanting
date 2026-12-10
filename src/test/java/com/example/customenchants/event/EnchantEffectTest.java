package com.example.customenchants.event;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.example.customenchants.config.Config;
import com.example.customenchants.enchantment.ModEnchantments;
import com.example.customenchants.network.ServerboundEnchantAbilityPayload;
import com.example.customenchants.network.ServerboundEnchantAbilityPayload.Ability;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.config.IConfigSpec.ILoadedConfig;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.flag.FeatureFlagLoader;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static com.example.customenchants.enchantment.ModEnchantments.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EnchantEffectTest {
    private final EnchantmentEventHandler base = new EnchantmentEventHandler();
    private final OceanEnchantmentHandler ocean = new OceanEnchantmentHandler();
    private final OceanExtraEnchantmentHandler oceanExtra = new OceanExtraEnchantmentHandler();
    private final NetherExtraEnchantmentHandler nether = new NetherExtraEnchantmentHandler();
    private final VoidExtraEnchantmentHandler voidExtra = new VoidExtraEnchantmentHandler();
    private final SkulkExtraEnchantmentHandler skulk = new SkulkExtraEnchantmentHandler();
    private MockedStatic<ModEnchantments> levels;
    private ServerPlayer player;
    private LivingEntity target;
    private Level level;
    private ItemStack weapon;
    private DamageSource melee;

    @BeforeAll
    static void bootstrapRegistries() throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        try (var flags = mockStatic(FeatureFlagLoader.class)) {
            Bootstrap.bootStrap();
        }
        var values = CommentedConfig.inMemory();
        Config.SPEC.correct(values);
        // FML's in-memory configuration record is package-private.
        var type = Class.forName("net.neoforged.fml.config.LoadedConfig");
        var constructor = type.getDeclaredConstructor(CommentedConfig.class, java.nio.file.Path.class,
                net.neoforged.fml.config.ModConfig.class);
        constructor.setAccessible(true);
        Config.SPEC.acceptConfig((ILoadedConfig) constructor.newInstance(values, null, null));
    }

    @AfterAll
    static void unloadConfig() {
        Config.SPEC.acceptConfig(null);
    }

    @BeforeEach
    void prepare() {
        levels = mockStatic(ModEnchantments.class);
        player = mock(ServerPlayer.class);
        when(player.isAlive()).thenReturn(true);
        target = mock(LivingEntity.class);
        level = mock(Level.class);
        weapon = new ItemStack(Items.DIAMOND_SWORD);
        melee = source(player);
        when(player.getMainHandItem()).thenReturn(weapon);
        var random = mock(RandomSource.class);
        when(player.getRandom()).thenReturn(random);
        when(level.getGameTime()).thenReturn(100L);
        bindEntity(player, Vec3.ZERO);
        bindEntity(target, new Vec3(4, 0, 0));
        when(player.blockPosition()).thenReturn(BlockPos.ZERO);
        when(player.getOnPos()).thenReturn(BlockPos.ZERO);
        for (var slot : EquipmentSlot.values()) {
            when(player.getItemBySlot(slot)).thenReturn(ItemStack.EMPTY);
        }
    }

    @AfterEach
    void releaseMocks() {
        levels.close();
    }

    private void bindEntity(LivingEntity entity, Vec3 position) {
        UUID id = UUID.randomUUID();
        when(entity.getUUID()).thenReturn(id);
        when(entity.getPersistentData()).thenReturn(new CompoundTag());
        when(entity.level()).thenReturn(level);
        when(entity.position()).thenReturn(position);
        when(entity.getBoundingBox()).thenReturn(AABB.ofSize(position, 1, 2, 1));
        when(entity.getDeltaMovement()).thenReturn(Vec3.ZERO);
    }

    private void equipped(ResourceKey<Enchantment> enchantment, int rank) {
        levels.when(() -> levelOnEquipment(player, enchantment)).thenReturn(rank);
    }

    private void held(ResourceKey<Enchantment> enchantment, int rank) {
        levels.when(() -> levelOn(player, enchantment, weapon)).thenReturn(rank);
    }

    private static DamageSource source(net.minecraft.world.entity.Entity attacker) {
        DamageSource source = mock(DamageSource.class);
        when(source.getEntity()).thenReturn(attacker);
        when(source.getDirectEntity()).thenReturn(attacker);
        return source;
    }

    private LivingDamageEvent.Pre pre(LivingEntity victim, DamageSource source, float damage) {
        return new LivingDamageEvent.Pre(victim, new DamageContainer(source, damage));
    }

    private LivingDamageEvent.Post post(LivingEntity victim, DamageSource source, float damage) {
        return new LivingDamageEvent.Post(victim, new DamageContainer(source, damage));
    }

    private static void addedEffect(LivingEntity entity, Holder<MobEffect> expected, int duration, int amplifier) {
        verify(entity).addEffect(argThat((MobEffectInstance effect) -> effect.getEffect() == expected
                && effect.getDuration() == duration && effect.getAmplifier() == amplifier));
    }

    @Test
    void life_steal() {
        held(LIFE_STEAL, 2);
        when(player.getHealth()).thenReturn(8f);
        when(player.getMaxHealth()).thenReturn(20f);
        base.onDamageDealt(post(target, melee, 0));
        verify(player, never()).heal(anyFloat());
        base.onDamageDealt(post(target, melee, 10));
        verify(player).heal((float) (10 * Config.LIFE_STEAL_PERCENT_2.get()));
    }

    @Test
    void time_break() {
        held(TIME_BREAK, 3);
        when(player.getRandom().nextDouble()).thenReturn(0.99, 0.0);
        base.onDamageDealt(post(target, melee, 10));
        verify(target, never()).addEffect(any());
        base.onDamageDealt(post(target, melee, 10));
        addedEffect(target, MobEffects.MOVEMENT_SLOWDOWN, Config.TIME_BREAK_DURATION_3.get(), 3);
    }

    @Test
    void critical_force() {
        held(CRITICAL_FORCE, 3);
        var normal = new CriticalHitEvent(player, target, 1, false);
        var critical = new CriticalHitEvent(player, target, 1.5f, true);
        base.onCriticalHit(normal);
        base.onCriticalHit(critical);
        assertEquals(1, normal.getDamageMultiplier());
        assertEquals(1.5f + (float) (3 * Config.CRITICAL_FORCE_BONUS_PER_LEVEL.get()), critical.getDamageMultiplier());
    }

    @Test
    void regeneration() {
        equipped(REGENERATION, 2);
        when(player.getHealth()).thenReturn(8f);
        when(player.getMaxHealth()).thenReturn(20f);
        player.invulnerableTime = 1;
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player, never()).heal(anyFloat());
        player.invulnerableTime = 0;
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player).heal(1);
    }

    @Test
    void velocity() {
        var attribute = new net.minecraft.world.entity.ai.attributes.AttributeInstance(Attributes.MOVEMENT_SPEED, ignored -> {});
        when(player.getAttribute(Attributes.MOVEMENT_SPEED)).thenReturn(attribute);
        var id = net.minecraft.resources.ResourceLocation.parse("nexus_enchanting:velocity");
        equipped(VELOCITY, 2);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        assertEquals(2 * Config.VELOCITY_BONUS_PER_LEVEL.get(), attribute.getModifier(id).amount());
        equipped(VELOCITY, 0);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        assertNull(attribute.getModifier(id));
    }

    @Test
    void hydrodynamics() {
        var swim = net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED;
        var attribute = mock(net.minecraft.world.entity.ai.attributes.AttributeInstance.class);
        when(player.getAttribute(swim)).thenReturn(attribute);
        equipped(HYDRODYNAMICS, 2);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(attribute).addTransientModifier(argThat(modifier -> modifier.amount() == 2 * Config.HYDRODYNAMICS_BONUS_PER_LEVEL.get()));
    }

    @Test
    void last_stand() {
        equipped(LAST_STAND, 2);
        when(player.getHealth()).thenReturn(1f);
        when(player.getMaxHealth()).thenReturn(20f);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(player, MobEffects.DAMAGE_RESISTANCE, Config.LAST_STAND_DURATION_TICKS.get(), 1);
        addedEffect(player, MobEffects.MOVEMENT_SPEED, Config.LAST_STAND_DURATION_TICKS.get(), 1);
    }

    @Test
    void aquatic_vision() {
        equipped(AQUATIC_VISION, 1);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player, never()).addEffect(any());
        when(player.isUnderWater()).thenReturn(true);
        base.onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(player, MobEffects.NIGHT_VISION, 220, 0);
        addedEffect(player, MobEffects.WATER_BREATHING, 220, 0);
    }

    @Test
    void soulbound() {
        when(level.getGameRules()).thenReturn(new GameRules());
        equipped(SOULBOUND, 2);
        player.experienceLevel = 10;
        player.experienceProgress = 0;
        player.totalExperience = 5000;
        base.onPlayerDeath(new LivingDeathEvent(player, melee));
        var xp = new LivingExperienceDropEvent(player, null, 70);
        base.onExperienceDropSoulbound(xp);
        var respawned = mock(ServerPlayer.class);
        base.onPlayerClone(new PlayerEvent.Clone(respawned, player, true));
        double kept = Math.min(1, 2 * Config.SOULBOUND_XP_KEPT_PER_LEVEL.get());
        assertEquals(Math.round(70 * (1 - (float) kept)), xp.getDroppedExperience());
        verify(respawned).giveExperiencePoints((int) Math.round(160 * kept));
    }

    @Test
    void undertow() {
        held(UNDERTOW, 2);
        when(target.isInWater()).thenReturn(true);
        ocean.onDamageDealt(post(target, melee, 10));
        verify(target).setDeltaMovement(new Vec3(-2 * Config.UNDERTOW_PULL_PER_LEVEL.get(), 0, 0));
        assertTrue(target.hurtMarked);
    }

    @Test
    void abyssal_bond() {
        held(ABYSSAL_BOND, 1);
        when(player.isUnderWater()).thenReturn(true);
        ocean.onDamageDealt(post(target, melee, 10));
        verify(target).setDeltaMovement(new Vec3(Config.ABYSSAL_BOND_KNOCKBACK_BONUS.get(), 0, 0));
    }

    @Test
    void bubble_guard() {
        held(BUBBLE_GUARD, 2);
        when(player.getUseItem()).thenReturn(weapon);
        when(player.isEyeInFluid(FluidTags.WATER)).thenReturn(true);
        when(player.getAirSupply()).thenReturn(280);
        when(player.getMaxAirSupply()).thenReturn(300);
        var damage = new DamageContainer(melee, 10);
        oceanExtra.onShieldBlock(new LivingShieldBlockEvent(player, damage, false));
        verify(player, never()).setAirSupply(anyInt());
        oceanExtra.onShieldBlock(new LivingShieldBlockEvent(player, damage, true));
        verify(player).setAirSupply(300);
    }

    @Test
    void sinking_strike() {
        held(SINKING_STRIKE, 2);
        oceanExtra.onDamageDealt(post(target, melee, 10));
        verify(target, never()).setDeltaMovement(any(Vec3.class));
        when(target.isInWater()).thenReturn(true);
        oceanExtra.onDamageDealt(post(target, melee, 10));
        verify(target).setDeltaMovement(new Vec3(0, -0.7, 0));
    }

    @Test
    void piglin_deception() {
        equipped(PIGLIN_DECEPTION, 1);
        var hit = pre(player, source(mock(AbstractPiglin.class)), 10);
        nether.onDamagePre(hit);
        assertEquals(0, hit.getNewDamage());
    }

    @Test
    void hellbane() {
        held(HELLBANE, 2);
        when(target.fireImmune()).thenReturn(true);
        var hit = pre(target, melee, 10);
        nether.onDamagePre(hit);
        assertEquals(14, hit.getNewDamage(), 0.0001);
    }

    @Test
    void soul_fire_aspect() {
        held(SOUL_FIRE_ASPECT, 2);
        var hit = pre(target, melee, 10);
        nether.onDamagePre(hit);
        assertEquals(14, hit.getNewDamage());
        nether.onDamageDealt(post(target, melee, hit.getNewDamage()));
        verify(target).setRemainingFireTicks(120);
    }

    @Test
    void hellfire() {
        held(HELLFIRE, 1);
        var first = pre(target, melee, 10);
        nether.onDamagePre(first);
        var second = pre(target, melee, 10);
        nether.onDamagePre(second);
        when(level.getGameTime()).thenReturn(220L);
        var expired = pre(target, melee, 10);
        nether.onDamagePre(expired);
        assertEquals(10, first.getNewDamage());
        assertEquals(11.2f, second.getNewDamage(), 0.0001);
        assertEquals(10, expired.getNewDamage());
    }

    @Test
    void infernal_barrage() {
        held(INFERNAL_BARRAGE, 2);
        when(player.getRandom().nextDouble()).thenReturn(0.99, 0.0);
        var failed = pre(target, melee, 10);
        nether.onDamagePre(failed);
        var success = pre(target, melee, 10);
        nether.onDamagePre(success);
        assertEquals(10, failed.getNewDamage());
        assertEquals(15, success.getNewDamage());
    }

    @Test
    void wither_protection() {
        equipped(WITHER_PROTECTION, 1);
        when(player.hasEffect(MobEffects.WITHER)).thenReturn(true);
        nether.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player).heal(0.5f);
    }

    @Test
    void core_destruction() {
        held(CORE_DESTRUCTION, 1);
        var slime = mock(Slime.class);
        bindEntity(slime, Vec3.ZERO);
        nether.onCoreDestruction(new LivingDeathEvent(slime, melee));
        var split = new MobSplitEvent(slime, List.of());
        nether.onSlimeSplit(split);
        assertTrue(split.isCanceled());
    }

    @Test
    void gaze_aversion() {
        equipped(GAZE_AVERSION, 1);
        var hit = pre(player, source(mock(EnderMan.class)), 10);
        voidExtra.onDamagePre(hit);
        assertEquals(0, hit.getNewDamage());
    }

    @Test
    void upward_strike() {
        held(UPWARD_STRIKE, 2);
        voidExtra.onDamageDealt(post(target, melee, 10));
        verify(target).setDeltaMovement(new Vec3(0, 0.6, 0));
    }

    @Test
    void dimensional_anchor() {
        held(DIMENSIONAL_ANCHOR, 2);
        voidExtra.onDamageDealt(post(target, melee, 10));
        var active = new EntityTeleportEvent(target, 10, 4, 3);
        voidExtra.onAnchoredTeleportAttempt(active);
        assertTrue(active.isCanceled());
        when(level.getGameTime()).thenReturn(241L);
        var expired = new EntityTeleportEvent(target, 10, 4, 3);
        voidExtra.onAnchoredTeleportAttempt(expired);
        assertFalse(expired.isCanceled());
    }

    @Test
    void shulker_stance() {
        equipped(SHULKER_STANCE, 3);
        var standing = pre(player, melee, 10);
        voidExtra.onDamagePreShulkerStance(standing);
        when(player.isShiftKeyDown()).thenReturn(true);
        var crouching = pre(player, melee, 10);
        voidExtra.onDamagePreShulkerStance(crouching);
        assertEquals(10, standing.getNewDamage());
        assertEquals(7, crouching.getNewDamage(), 0.0001);
    }

    @Test
    void skulk_adaptation() {
        equipped(SKULK_ADAPTATION, 2);
        when(player.hasEffect(MobEffects.DARKNESS)).thenReturn(true);
        skulk.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player).removeEffect(MobEffects.DARKNESS);
        addedEffect(player, MobEffects.NIGHT_VISION, 60, 0);
    }

    @Test
    void sonic_cleave() {
        held(SONIC_CLEAVE, 2);
        when(target.getAttributeValue(Attributes.ARMOR)).thenReturn(10d);
        var hit = pre(target, melee, 10);
        skulk.onSonicCleave(hit);
        assertEquals(13, hit.getNewDamage(), 0.0001);
    }

    @Test
    void catalyst_absorption() {
        held(CATALYST_ABSORPTION, 2);
        skulk.onKillCatalystAbsorption(new LivingDeathEvent(target, melee));
        verify(player).giveExperiencePoints(6);
        var xp = new LivingExperienceDropEvent(target, player, 20);
        skulk.onExperienceDrop(xp);
        assertEquals(30, xp.getDroppedExperience());
        var playerXp = new LivingExperienceDropEvent(mock(ServerPlayer.class), player, 20);
        skulk.onExperienceDrop(playerXp);
        assertEquals(20, playerXp.getDroppedExperience());
    }

    @Test
    void life_erosion() {
        held(LIFE_EROSION, 2);
        skulk.onDamageDealt(post(target, melee, 10));
        var active = new LivingHealEvent(target, 10);
        skulk.onHeal(active);
        assertEquals(4, active.getAmount());
        when(level.getGameTime()).thenReturn(301L);
        var expired = new LivingHealEvent(target, 10);
        skulk.onHeal(expired);
        assertEquals(10, expired.getAmount());
    }

    @Test
    void tidal_step() {
        heldInSlot(TIDAL_STEP, EquipmentSlot.FEET, 2);
        when(player.isSprinting()).thenReturn(true);
        var tick = new PlayerTickEvent.Pre(player);
        ocean.onPlayerTick(tick);
        verify(player, never()).setDeltaMovement(any(Vec3.class));
        when(player.isInWater()).thenReturn(true);
        when(player.getLookAngle()).thenReturn(new Vec3(1, 0, 0));
        ocean.onPlayerTick(tick);
        ocean.onPlayerTick(tick);
        verify(player).setDeltaMovement(new Vec3(2 * Config.TIDAL_STEP_BURST_PER_LEVEL.get(), 0.05, 0));
    }

    private void heldInSlot(ResourceKey<Enchantment> enchantment, EquipmentSlot slot, int rank) {
        when(player.getItemBySlot(slot)).thenReturn(weapon);
        held(enchantment, rank);
    }

    @Test
    void depthbound() {
        equipped(DEPTHBOUND, 1);
        when(player.isUnderWater()).thenReturn(true);
        when(level.getSeaLevel()).thenReturn(63);
        when(player.getY()).thenReturn(-20d);
        ocean.onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(player, MobEffects.FIRE_RESISTANCE, 100, 0);
        addedEffect(player, MobEffects.NIGHT_VISION, 240, 0);
    }

    @Test
    void leviathans_wake() {
        heldInSlot(LEVIATHANS_WAKE, EquipmentSlot.FEET, 1);
        when(player.isInWater()).thenReturn(true);
        when(player.getDeltaMovement()).thenReturn(new Vec3(1, 0, 0));
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(player, target));
        when(level.getEntitiesOfClass(eq(net.minecraft.world.entity.vehicle.Boat.class), any(AABB.class))).thenReturn(List.of());
        ocean.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(target).setDeltaMovement(new Vec3(0, 0, 0.1));
        addedEffect(target, MobEffects.GLOWING, 60, 0);
    }

    @Test
    void dredger() {
        held(DREDGER, 2);
        when(player.isInWater()).thenReturn(true);
        var item = mock(ItemEntity.class);
        when(item.position()).thenReturn(new Vec3(3, 0, 0));
        when(item.getDeltaMovement()).thenReturn(Vec3.ZERO);
        when(level.getEntitiesOfClass(eq(ItemEntity.class), any(AABB.class))).thenReturn(List.of());
        // The real constructor also queries FML's global server for unrelated vanilla XP effects.
        var drops = mock(net.neoforged.neoforge.event.level.BlockDropsEvent.class);
        when(drops.getPos()).thenReturn(BlockPos.ZERO);
        when(drops.getBreaker()).thenReturn(player);
        when(drops.getTool()).thenReturn(weapon);
        when(drops.getDrops()).thenReturn(List.of(item));
        ocean.onBlockBreakDredger(drops);
        verify(item).setDeltaMovement(new Vec3(-0.15, 0, 0));
    }

    @Test
    void saltblood() {
        equipped(SALTBLOOD, 1);
        when(player.isUnderWater()).thenReturn(true);
        when(target.isInWater()).thenReturn(true);
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(player, target));
        ocean.onPlayerHurtSaltblood(post(player, melee, 5));
        addedEffect(target, MobEffects.GLOWING, Config.SALTBLOOD_DURATION_TICKS.get(), 0);
        verify(player, never()).addEffect(any());
    }

    @Test
    void hellbound() {
        equipped(HELLBOUND, 1);
        when(melee.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)).thenReturn(true);
        var handler = new NetherEnchantmentHandler();
        var first = pre(player, melee, 10);
        var second = pre(player, melee, 10);
        handler.onDamagePreHellboundAndAbsorb(first);
        handler.onDamagePreHellboundAndAbsorb(second);
        assertEquals(0, first.getNewDamage());
        assertEquals(10, second.getNewDamage());
        addedEffect(player, MobEffects.FIRE_RESISTANCE, Config.HELLBOUND_IMMUNITY_TICKS.get(), 0);
    }

    @Test
    void magmaheart() {
        equipped(MAGMAHEART, 1);
        when(level.getBlockState(any(BlockPos.class))).thenReturn(Blocks.MAGMA_BLOCK.defaultBlockState());
        var handler = new NetherEnchantmentHandler();
        handler.onDamageTakenMagmaheart(post(player, melee, 8));
        var first = pre(target, melee, 10);
        var second = pre(target, melee, 10);
        handler.onMagmaheartAttack(first);
        handler.onMagmaheartAttack(second);
        assertEquals(10 + (float) Math.min(Config.MAGMAHEART_MAX_HEAT.get(), 8 * Config.MAGMAHEART_STORE_RATIO.get()),
                first.getNewDamage());
        assertEquals(10, second.getNewDamage());
    }

    @Test
    void ashbound() {
        equipped(ASHBOUND, 1);
        when(level.dimension()).thenReturn(Level.NETHER);
        when(player.getMaxHealth()).thenReturn(20f);
        var death = new LivingDeathEvent(player, melee);
        var handler = new NetherEnchantmentHandler();
        handler.onDeathAshbound(death);
        assertTrue(death.isCanceled());
        verify(player).setHealth(4);
        addedEffect(player, MobEffects.DAMAGE_RESISTANCE, Config.ASHBOUND_DURATION_TICKS.get(), 4);
        var onCooldown = new LivingDeathEvent(player, melee);
        handler.onDeathAshbound(onCooldown);
        assertFalse(onCooldown.isCanceled());
    }

    @Test
    void pyroclasm() {
        heldInSlot(PYROCLASM, EquipmentSlot.FEET, 2);
        when(level.dimension()).thenReturn(Level.NETHER);
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(target));
        new NetherEnchantmentHandler().onFallPyroclasm(new LivingFallEvent(player, 20, 1));
        verify(target).setDeltaMovement(new Vec3(0.6, 0.35, 0));
        verify(player).clearFire();
    }

    @Test
    void pyro_mending() {
        equipped(PYRO_MENDING, 2);
        var inventory = new net.minecraft.world.entity.player.Inventory(player);
        var boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.setDamageValue(9);
        inventory.armor.set(0, boots);
        when(player.getInventory()).thenReturn(inventory);
        when(melee.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)).thenReturn(true);
        nether.onDamageTakenPyroMending(post(player, melee, 4));
        assertEquals(7, boots.getDamageValue());
    }

    @Test
    void obsidian_aegis() {
        equipped(OBSIDIAN_AEGIS, 1);
        var armor = new net.minecraft.world.entity.ai.attributes.AttributeInstance(Attributes.ARMOR, ignored -> {});
        when(player.getAttribute(Attributes.ARMOR)).thenReturn(armor);
        nether.onPlayerHurtObsidianAegis(post(player, melee, 5));
        nether.onPlayerTick(new PlayerTickEvent.Pre(player));
        assertEquals(0.5, armor.getValue());
        equipped(OBSIDIAN_AEGIS, 0);
        nether.onPlayerTick(new PlayerTickEvent.Pre(player));
        assertEquals(0, armor.getValue());
    }

    @Test
    void gravity_well() {
        held(GRAVITY_WELL, 2);
        when(player.isShiftKeyDown()).thenReturn(true);
        var nearby = mock(LivingEntity.class);
        bindEntity(nearby, new Vec3(5, 0, 0));
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(nearby));
        new VoidEnchantmentHandler().onDamageDealtGravityWell(post(target, melee, 5));
        verify(nearby).setDeltaMovement(new Vec3(-0.25, 0, 0));
        assertTrue(nearby.hurtMarked);
    }

    @Test
    void singularity() {
        held(SINGULARITY, 1);
        var other = mock(ServerPlayer.class);
        bindEntity(other, Vec3.ZERO);
        when(other.getMainHandItem()).thenReturn(weapon);
        levels.when(() -> levelOn(other, SINGULARITY, weapon)).thenReturn(1);
        var nearby = mock(LivingEntity.class);
        bindEntity(nearby, new Vec3(5, 0, 0));
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(nearby));
        var handler = new VoidEnchantmentHandler();
        for (int i = 0; i < 4; i++) handler.onDamageDealtSingularity(post(target, melee, 5));
        handler.onDamageDealtSingularity(post(target, source(other), 5));
        verify(nearby, times(5)).setDeltaMovement(new Vec3(-0.12, 0, 0));
        handler.onDamageDealtSingularity(post(target, melee, 5));
        verify(nearby).setDeltaMovement(new Vec3(0.8, 0.3, 0));
    }

    @Test
    void obsidian_shatter() {
        held(OBSIDIAN_SHATTER, 2);
        var soft = new PlayerEvent.BreakSpeed(player, Blocks.STONE.defaultBlockState(), 4, BlockPos.ZERO);
        var hard = new PlayerEvent.BreakSpeed(player, Blocks.OBSIDIAN.defaultBlockState(), 4, BlockPos.ZERO);
        voidExtra.onBreakSpeed(soft);
        voidExtra.onBreakSpeed(hard);
        assertEquals(4, soft.getNewSpeed());
        assertEquals(8, hard.getNewSpeed());
    }

    @Test
    void magnetize() {
        held(MAGNETIZE, 1);
        var inventory = mock(net.minecraft.world.entity.player.Inventory.class);
        when(player.getInventory()).thenReturn(inventory);
        var drop = mock(ItemEntity.class);
        when(drop.getItem()).thenReturn(new ItemStack(Items.DIAMOND, 5));
        when(inventory.add(any(ItemStack.class))).thenAnswer(invocation -> {
            invocation.<ItemStack>getArgument(0).shrink(3);
            return true;
        });
        var event = new LivingDropsEvent(target, melee, new java.util.ArrayList<>(List.of(drop)), true);
        base.onLivingDrops(event);
        assertEquals(List.of(drop), List.copyOf(event.getDrops()));
        verify(drop).setItem(argThat(stack -> stack.is(Items.DIAMOND) && stack.getCount() == 2));
    }

    @Test
    void silence() {
        heldInSlot(SILENCE, EquipmentSlot.FEET, 1);
        assertTrue(vibration(GameEvent.HIT_GROUND).isCanceled());
        assertFalse(vibration(GameEvent.BLOCK_DESTROY).isCanceled());
    }

    @Test
    void silent_step() {
        heldInSlot(SILENT_STEP, EquipmentSlot.FEET, 1);
        assertTrue(vibration(GameEvent.STEP).isCanceled());
        assertFalse(vibration(GameEvent.SPLASH).isCanceled());
    }

    @Test
    void sculkstep() {
        heldInSlot(SCULKSTEP, EquipmentSlot.FEET, 1);
        when(level.getBlockState(BlockPos.ZERO)).thenReturn(Blocks.STONE.defaultBlockState(), Blocks.SCULK.defaultBlockState());
        assertFalse(vibration(GameEvent.STEP).isCanceled());
        assertTrue(vibration(GameEvent.STEP).isCanceled());
    }

    @Test
    void silent_touch() {
        held(SILENT_TOUCH, 1);
        assertTrue(vibration(GameEvent.BLOCK_DESTROY).isCanceled());
        assertFalse(vibration(GameEvent.STEP).isCanceled());
    }

    private VanillaGameEvent vibration(Holder<GameEvent> vibration) {
        var event = new VanillaGameEvent(level, vibration, Vec3.ZERO, GameEvent.Context.of(player));
        new SkulkEnchantmentHandler().onVibration(event);
        return event;
    }

    @Test
    void echolocation() {
        heldInSlot(ECHOLOCATION, EquipmentSlot.HEAD, 1);
        when(player.isShiftKeyDown()).thenReturn(true);
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(target));
        new SkulkEnchantmentHandler().onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(target, MobEffects.GLOWING, 40, 0);
    }

    @Test
    void vibrant_mark() {
        held(VIBRANT_MARK, 1);
        when(player.isShiftKeyDown()).thenReturn(true);
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(target));
        var handler = new SkulkEnchantmentHandler();
        handler.onDamageDealt(post(target, melee, 5));
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(target, MobEffects.GLOWING, 30, 0);
        when(level.getGameTime()).thenReturn(301L);
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        addedEffect(target, MobEffects.GLOWING, 30, 0);
    }

    @Test
    void resonance() {
        held(RESONANCE, 1);
        var handler = new SkulkEnchantmentHandler();
        for (int i = 0; i < 5; i++) handler.onPlayerHurtChargesResonance(post(player, melee, 5));
        var first = pre(target, melee, 10);
        var second = pre(target, melee, 10);
        handler.onCombatBonuses(first);
        handler.onCombatBonuses(second);
        assertEquals(13, first.getNewDamage());
        assertEquals(10, second.getNewDamage());
    }

    @Test
    void wardens_challenge() {
        held(WARDENS_CHALLENGE, 1);
        var handler = new SkulkEnchantmentHandler();
        var warden = mock(Warden.class);
        var first = pre(warden, melee, 10);
        handler.onCombatBonuses(first);
        when(level.getGameTime()).thenReturn(900L);
        var second = pre(warden, melee, 10);
        handler.onCombatBonuses(second);
        assertEquals(10, first.getNewDamage());
        assertEquals(16, second.getNewDamage());
    }

    @Test
    void deep_listener() {
        equipped(DEEP_LISTENER, 1);
        var hostile = mock(Monster.class);
        when(hostile.isAlive()).thenReturn(true);
        when(level.getEntitiesOfClass(eq(Monster.class), any(AABB.class))).thenReturn(List.of(hostile));
        when(level.getRandom()).thenReturn(RandomSource.create(12L));
        player.connection = mock(net.minecraft.server.network.ServerGamePacketListenerImpl.class);
        var handler = new SkulkEnchantmentHandler();
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(player.connection).send(any(net.minecraft.network.protocol.game.ClientboundSoundPacket.class));
    }

    @Test
    void paradox() {
        equipped(PARADOX, 1);
        when(player.getHealth()).thenReturn(6f);
        when(player.getAbsorptionAmount()).thenReturn(5f);
        var handler = new NexusThemeEnchantmentHandler();
        var survivable = pre(player, melee, 10);
        handler.onDamagePreParadox(survivable);
        assertEquals(10, survivable.getNewDamage());
        var disabled = pre(player, melee, 12);
        Config.ENABLE_PARADOX.set(false);
        try {
            handler.onDamagePreParadox(disabled);
            assertEquals(12, disabled.getNewDamage());
        } finally {
            Config.ENABLE_PARADOX.set(true);
        }
        var lethal = pre(player, melee, 12);
        handler.onDamagePreParadox(lethal);
        assertEquals(0, lethal.getNewDamage());
        addedEffect(player, MobEffects.DAMAGE_RESISTANCE, 60, 4);
    }

    @Test
    void barrier() {
        equipped(BARRIER, 1);
        var projectile = mock(Projectile.class);
        when(projectile.position()).thenReturn(new Vec3(2, 0, 0));
        when(projectile.getDeltaMovement()).thenReturn(new Vec3(-3, 0, 0));
        when(level.getEntitiesOfClass(eq(Projectile.class), any(AABB.class))).thenReturn(List.of(projectile));
        var handler = new NexusThemeEnchantmentHandler();
        var tick = new PlayerTickEvent.Pre(player);
        Config.ENABLE_BARRIER.set(false);
        try {
            handler.onPlayerTick(tick);
            verify(projectile, never()).setDeltaMovement(any(Vec3.class));
        } finally {
            Config.ENABLE_BARRIER.set(true);
        }
        handler.onPlayerTick(tick);
        assertTrue(projectile.hurtMarked);
        verify(projectile).setDeltaMovement(new Vec3(3, 0, 0));
    }

    private ServerLevel useServerWorld() {
        var world = mock(ServerLevel.class);
        level = world;
        when(world.getGameTime()).thenReturn(100L);
        when(world.dimension()).thenReturn(Level.OVERWORLD);
        when(world.hasChunkAt(any(BlockPos.class))).thenReturn(true);
        var border = new net.minecraft.world.level.border.WorldBorder();
        when(world.getWorldBorder()).thenReturn(border);
        when(world.getBlockState(any(BlockPos.class))).thenReturn(Blocks.STONE.defaultBlockState());
        when(world.noCollision(eq(player), any(AABB.class))).thenReturn(true);
        when(player.serverLevel()).thenReturn(world);
        when(player.level()).thenReturn(world);
        when(player.getLookAngle()).thenReturn(new Vec3(1, 0, 0));
        return world;
    }

    private void activate(Ability ability) {
        new ServerboundEnchantAbilityPayload(ability).handle(player);
    }

    @Test
    void infernal_recall() {
        var world = useServerWorld();
        activate(Ability.INFERNAL_RECALL); // No relevant equipment.
        equipped(INFERNAL_RECALL, 1);
        when(world.getGameTime()).thenReturn(110L);
        activate(Ability.INFERNAL_RECALL);
        verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
        when(player.blockPosition()).thenReturn(new BlockPos(10, 0, 0));
        when(world.getGameTime()).thenReturn(120L);
        activate(Ability.INFERNAL_RECALL);
        verify(player).teleportTo(0.5, 0, 0.5);
    }

    @Test
    void nullstep() {
        var world = useServerWorld();
        equipped(NULLSTEP, 1);
        when(world.noCollision(eq(player), any(AABB.class))).thenReturn(false);
        activate(Ability.NULLSTEP);
        verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
        when(world.noCollision(eq(player), any(AABB.class))).thenReturn(true);
        when(world.getGameTime()).thenReturn(200L);
        activate(Ability.NULLSTEP);
        when(world.getGameTime()).thenReturn(220L);
        activate(Ability.NULLSTEP);
        verify(player).teleportTo(4, 0, 0);
    }

    @Test
    void phase() {
        var world = useServerWorld();
        equipped(PHASE, 1);
        when(player.onGround()).thenReturn(true);
        when(world.getBlockCollisions(eq(player), any(AABB.class))).thenReturn(List.of());
        var handler = new VoidEnchantmentHandler();
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        activate(Ability.PHASE);
        when(world.getGameTime()).thenReturn(170L);
        activate(Ability.PHASE);
        verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
        when(world.getGameTime()).thenReturn(180L);
        when(world.getBlockCollisions(eq(player), any(AABB.class)))
                .thenReturn(List.of(net.minecraft.world.phys.shapes.Shapes.block()), List.of());
        activate(Ability.PHASE);
        verify(player).teleportTo(0.5, 0, 0);
    }

    @Test
    void endstep() {
        useServerWorld();
        equipped(ENDSTEP, 1);
        activate(Ability.ENDSTEP);
        activate(Ability.ENDSTEP); // Repeated packet from the same press.
        verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
        when(player.blockPosition()).thenReturn(new BlockPos(10, 0, 0));
        when(level.getGameTime()).thenReturn(110L);
        activate(Ability.ENDSTEP);
        verify(player).teleportTo(0.5, 0, 0.5);
    }

    @Test
    void abilityPacketsRoundTrip() {
        for (Ability ability : Ability.values()) {
            var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(
                    io.netty.buffer.Unpooled.buffer(), net.minecraft.core.RegistryAccess.EMPTY);
            try {
                var payload = new ServerboundEnchantAbilityPayload(ability);
                ServerboundEnchantAbilityPayload.CODEC.encode(buffer, payload);
                assertEquals(payload, ServerboundEnchantAbilityPayload.CODEC.decode(buffer));
                assertFalse(buffer.isReadable());
            } finally {
                buffer.release();
            }
        }
    }

    @Test
    void abilityKeysHaveSeparateDefaultsAndCanBeRebound() {
        var defaults = java.util.Map.of(
                "shadow_step", com.mojang.blaze3d.platform.InputConstants.KEY_V,
                "nullstep", com.mojang.blaze3d.platform.InputConstants.KEY_B,
                "phase", com.mojang.blaze3d.platform.InputConstants.KEY_G,
                "endstep", com.mojang.blaze3d.platform.InputConstants.KEY_H,
                "infernal_recall", com.mojang.blaze3d.platform.InputConstants.KEY_J,
                "reality_anchor", com.mojang.blaze3d.platform.InputConstants.KEY_N);
        for (Ability ability : Ability.values()) {
            var mapping = com.example.customenchants.client.keybind.ModKeyBindings.forEnchantment(ability.enchantmentId());
            assertNotNull(mapping);
            assertEquals(defaults.get(ability.enchantmentId()).intValue(), mapping.getDefaultKey().getValue());
            var key = com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                    .getOrCreate(com.mojang.blaze3d.platform.InputConstants.KEY_K);
            try {
                mapping.setKey(key);
                assertEquals(key, com.example.customenchants.client.keybind.ModKeyBindings
                        .forEnchantment(ability.enchantmentId()).getKey());
            } finally {
                mapping.setKey(mapping.getDefaultKey());
            }
        }
    }

    @Test
    void spectatorsCannotRequestAbilities() {
        useServerWorld();
        equipped(NULLSTEP, 1);
        when(player.isSpectator()).thenReturn(true);
        activate(Ability.NULLSTEP);
        verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
    }

    @Test
    void voidwalk() {
        useServerWorld();
        equipped(VOIDWALK, 1);
        when(player.onGround()).thenReturn(true);
        var handler = new VoidEnchantmentHandler();
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        player.experienceLevel = 10;
        player.totalExperience = 5000;
        var source = mock(DamageSource.class);
        when(source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)).thenReturn(true);
        var event = pre(player, source, 10);
        handler.onDamagePre(event);
        assertEquals(0, event.getNewDamage());
        verify(player).teleportTo(0.5, 0, 0.5);
        verify(player).giveExperiencePoints(-24);
    }

    @Test
    void chorus_evasion() {
        var world = useServerWorld();
        equipped(CHORUS_EVASION, 1);
        when(player.getRandom().nextDouble()).thenReturn(0d, 0.7d, 0.5d);
        var event = pre(player, melee, 10);
        voidExtra.onDamagePreChorusEvasion(event);
        assertEquals(0, event.getNewDamage());
        verify(player).teleportTo(doubleThat(x -> Math.abs(x - 2) < 0.0001), eq(0d), eq(0d));
        when(world.hasChunkAt(any(BlockPos.class))).thenReturn(false);
        var unloaded = pre(player, melee, 10);
        when(player.getRandom().nextDouble()).thenReturn(0d);
        voidExtra.onDamagePreChorusEvasion(unloaded);
        assertEquals(10, unloaded.getNewDamage());
    }

    @Test
    void event_horizon() {
        equipped(EVENT_HORIZON, 2);
        when(player.isShiftKeyDown()).thenReturn(true);
        var item = mock(ItemEntity.class);
        when(item.position()).thenReturn(new Vec3(2, 0, 0));
        when(item.getDeltaMovement()).thenReturn(Vec3.ZERO);
        when(level.getEntitiesOfClass(eq(ItemEntity.class), any(AABB.class))).thenReturn(List.of(item));
        new VoidEnchantmentHandler().onPlayerTick(new PlayerTickEvent.Pre(player));
        verify(item).setDeltaMovement(new Vec3(-0.00625, 0, -0.0225));
    }

    @Test
    void depth_angler() {
        var rod = new ItemStack(Items.FISHING_ROD);
        when(player.getMainHandItem()).thenReturn(rod);
        levels.when(() -> levelOn(player, DEPTH_ANGLER, rod)).thenReturn(2);
        var hook = mock(net.minecraft.world.entity.projectile.FishingHook.class);
        when(hook.blockPosition()).thenReturn(BlockPos.ZERO);
        // The isolated registry fixture does not load the water tag.
        var water = mock(net.minecraft.world.level.material.FluidState.class);
        when(water.is(FluidTags.WATER)).thenReturn(true);
        when(level.getFluidState(any(BlockPos.class))).thenReturn(water);
        when(player.getRandom().nextDouble()).thenReturn(0.7d, 0.5d);
        when(player.addItem(any(ItemStack.class))).thenReturn(true);
        var event = mock(net.neoforged.neoforge.event.entity.player.ItemFishedEvent.class);
        when(event.getEntity()).thenReturn(player);
        when(event.getHookEntity()).thenReturn(hook);
        oceanExtra.onFished(event);
        verify(player, never()).addItem(any(ItemStack.class));
        oceanExtra.onFished(event);
        verify(player).addItem(argThat(stack -> stack.is(Items.NAUTILUS_SHELL) && stack.getCount() == 1));
    }

    @Test
    void soulflare() {
        useServerWorld();
        held(SOULFLARE, 1);
        when(player.position()).thenReturn(new Vec3(4, 0, 0));
        var handler = new NetherEnchantmentHandler();
        handler.onKillSoulflare(new LivingDeathEvent(target, melee));
        handler.onPlayerTick(new PlayerTickEvent.Pre(player));
        handler.onDamageDealt(post(target, melee, 10));
        handler.onDamageDealt(post(target, melee, 10));
        verify(target).setRemainingFireTicks(Config.SOULFLARE_BURN_TICKS.get());
    }

    @Test
    void reality_anchor() {
        equipped(REALITY_ANCHOR, 1);
        var inventory = new net.minecraft.world.entity.player.Inventory(player);
        var food = new net.minecraft.world.food.FoodData();
        food.setFoodLevel(17);
        inventory.items.set(0, new ItemStack(Items.DIAMOND, 3));
        inventory.items.set(1, new ItemStack(Items.APPLE, 2));
        when(player.getFoodData()).thenReturn(food);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getHealth()).thenReturn(15f);
        when(player.registryAccess()).thenReturn(net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY));
        activate(Ability.REALITY_ANCHOR);
        food.setFoodLevel(11);
        inventory.items.set(0, ItemStack.EMPTY);
        inventory.items.set(5, inventory.items.set(1, ItemStack.EMPTY));
        when(level.getGameTime()).thenReturn(110L + Config.REALITY_ANCHOR_COOLDOWN_TICKS.get());
        activate(Ability.REALITY_ANCHOR);
        verify(player).setHealth(15);
        assertEquals(17, food.getFoodLevel());
        assertTrue(inventory.items.get(0).isEmpty());
        assertTrue(inventory.items.get(1).is(Items.APPLE));
        assertEquals(2, inventory.items.get(1).getCount());
        assertTrue(inventory.items.get(5).isEmpty());
    }

    @Test
    void chorus_piercing() throws java.io.IOException {
        try (var input = getClass().getResourceAsStream("/data/nexus_enchanting/enchantment/chorus_piercing.json")) {
            assertNotNull(input);
            var definition = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var value = definition.getAsJsonObject("effects").getAsJsonArray("minecraft:projectile_piercing")
                    .get(0).getAsJsonObject().get("effect");
            var effect = net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect.CODEC
                    .parse(com.mojang.serialization.JsonOps.INSTANCE, value).getOrThrow();
            assertEquals(1f, effect.process(1, RandomSource.create(1L), 0f));
        }
    }

    @Test
    void ender_gaze() {
        var arrow = mock(net.minecraft.world.entity.projectile.AbstractArrow.class);
        var bow = mock(ItemStack.class);
        when(bow.isEnchanted()).thenReturn(true);
        when(arrow.getWeaponItem()).thenReturn(bow);
        when(arrow.getOwner()).thenReturn(player);
        when(arrow.position()).thenReturn(Vec3.ZERO);
        when(arrow.getBoundingBox()).thenReturn(AABB.ofSize(Vec3.ZERO, 1, 1, 1));
        when(arrow.getDeltaMovement()).thenReturn(new Vec3(2, 0, 0));
        when(arrow.level()).thenReturn(level);
        when(target.isAlive()).thenReturn(true);
        when(target.getBoundingBox()).thenReturn(AABB.ofSize(new Vec3(4, 0, 2), 1, 1, 1));
        when(level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class))).thenReturn(List.of(target));
        levels.when(() -> levelOn(player, ENDER_GAZE, bow)).thenReturn(2);
        VoidExtraEnchantmentHandler.applyEnderGaze(arrow);
        verify(arrow).setDeltaMovement(argThat((Vec3 movement) -> movement.z > 0 && Math.abs(movement.length() - 2) < 0.0001));
    }

    @Test
    void void_snipe() {
        var world = useServerWorld();
        var arrow = mock(net.minecraft.world.entity.projectile.AbstractArrow.class);
        when(arrow.getOwner()).thenReturn(player);
        when(arrow.getWeaponItem()).thenReturn(weapon);
        when(arrow.position()).thenReturn(Vec3.ZERO);
        when(arrow.getDeltaMovement()).thenReturn(new Vec3(2, 0, 0));
        held(VOID_SNIPE, 1);
        var hit = new net.minecraft.world.phys.BlockHitResult(new Vec3(8, 0, 0), net.minecraft.core.Direction.WEST,
                new BlockPos(8, 0, 0), false);
        when(world.clip(any(net.minecraft.world.level.ClipContext.class))).thenReturn(hit);
        when(world.getEntities(eq(arrow), any(AABB.class), any())).thenReturn(List.of());
        var event = new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(arrow, world);
        voidExtra.onProjectileSpawn(event);
        verify(arrow).setPos(7.7, 0, 0);
    }

    @Test
    void cinderstep() throws ReflectiveOperationException {
        var world = useServerWorld();
        heldInSlot(CINDERSTEP, EquipmentSlot.FEET, 1);
        var pos = BlockPos.ZERO.below();
        var flowing = Blocks.LAVA.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 5);
        var crust = mock(com.example.customenchants.block.CinderstepCrustBlock.class, CALLS_REAL_METHODS);
        var originalState = mock(net.minecraft.world.level.block.state.BlockState.class);
        var crustState = mock(net.minecraft.world.level.block.state.BlockState.class);
        doReturn(originalState).when(crust).defaultBlockState();
        when(originalState.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 5)).thenReturn(crustState);
        when(crustState.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL)).thenReturn(5);
        when(world.getBlockState(pos)).thenReturn(flowing);
        when(world.setBlockAndUpdate(pos, crustState)).thenReturn(true);
        var deferred = com.example.customenchants.block.ModBlocks.CINDERSTEP_CRUST;
        withDeferredValue(deferred, crust, () -> new NetherEnchantmentHandler().onPlayerTick(new PlayerTickEvent.Pre(player)));
        verify(world).setBlockAndUpdate(pos, crustState);
        verify(world).scheduleTick(pos, crust, Config.CINDERSTEP_DURATION_PER_LEVEL.get());
        var tick = com.example.customenchants.block.CinderstepCrustBlock.class.getDeclaredMethod("tick",
                net.minecraft.world.level.block.state.BlockState.class, ServerLevel.class, BlockPos.class, RandomSource.class);
        tick.setAccessible(true);
        tick.invoke(crust, crustState, world, pos, RandomSource.create(1L));
        verify(world).setBlockAndUpdate(pos, flowing);
    }

    private static <R> void withDeferredValue(net.neoforged.neoforge.registries.DeferredHolder<R, ?> deferred, R value,
                                               Runnable action) throws ReflectiveOperationException {
        var field = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
        field.setAccessible(true);
        var original = field.get(deferred);
        field.set(deferred, Holder.direct(value));
        try {
            action.run();
        } finally {
            field.set(deferred, original);
        }
    }

    @Test
    void echo() throws ReflectiveOperationException {
        var world = useServerWorld();
        equipped(ECHO, 1);
        var hostile = mock(Monster.class);
        when(hostile.isAlive()).thenReturn(true);
        when(world.getEntitiesOfClass(eq(Monster.class), any(AABB.class))).thenReturn(List.of(hostile));
        withDeferredValue(com.example.customenchants.particle.ModParticles.VOID_MOTE, net.minecraft.core.particles.ParticleTypes.PORTAL,
                () -> base.onPlayerTick(new PlayerTickEvent.Pre(player)));
        addedEffect(hostile, MobEffects.GLOWING, 30, 0);
    }

    @Test
    void lightning_strike() throws ReflectiveOperationException {
        var world = useServerWorld();
        when(world.enabledFeatures()).thenReturn(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS);
        held(LIGHTNING_STRIKE, 3);
        try (var bolts = mockConstruction(net.minecraft.world.entity.LightningBolt.class)) {
            withDeferredValue(com.example.customenchants.particle.ModParticles.LIGHTNING_SPARK,
                    net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, () -> {
                        base.onDamageDealt(post(target, melee, 10));
                        base.onDamageDealt(post(target, melee, 10));
                    });
            assertEquals(1, bolts.constructed().size());
            var bolt = bolts.constructed().getFirst();
            verify(bolt).setCause(player);
            verify(bolt).setVisualOnly(false);
            verify(world).addFreshEntity(bolt);
        }
    }

    @Test
    void shadow_step() throws ReflectiveOperationException {
        var world = useServerWorld();
        heldInSlot(SHADOW_STEP, EquipmentSlot.FEET, 1);
        withDeferredValue(com.example.customenchants.particle.ModParticles.SHADOW_SMOKE,
                net.minecraft.core.particles.ParticleTypes.SMOKE, () -> {
                    when(world.noCollision(eq(player), any(AABB.class))).thenReturn(false);
                    activate(Ability.SHADOW_STEP);
                    verify(player, never()).teleportTo(anyDouble(), anyDouble(), anyDouble());
                    when(world.noCollision(eq(player), any(AABB.class))).thenReturn(true);
                    when(world.getGameTime()).thenReturn(110L);
                    activate(Ability.SHADOW_STEP);
                    activate(Ability.SHADOW_STEP);
                });
        verify(player).teleportTo(Config.SHADOW_STEP_DISTANCE_1.get().doubleValue(), 0.05, 0);
    }

    @Test
    void gravity_stability() throws ReflectiveOperationException {
        var mixin = Class.forName("com.example.customenchants.mixin.LevitationMixin");
        var speed = mixin.getDeclaredMethod("nexusEnchanting$levitationSpeed", LivingEntity.class, double.class);
        speed.setAccessible(true);
        assertEquals(0.05d, speed.invoke(null, player, 0.05d));
        equipped(GRAVITY_STABILITY, 3);
        assertEquals(0.0275d, (double) speed.invoke(null, player, 0.05d), 0.000001);
    }

    @Test
    void upstream() throws ReflectiveOperationException {
        heldInSlot(UPSTREAM, EquipmentSlot.FEET, 1);
        var type = net.neoforged.neoforge.fluids.FluidType.class;
        var water = mock(type);
        var other = mock(type);
        when(player.isPushedByFluid(other)).thenReturn(true);
        var mixin = Class.forName("com.example.customenchants.mixin.EntityFluidMixin");
        var redirect = mixin.getDeclaredMethod("nexusEnchanting$waterPush", net.minecraft.world.entity.Entity.class, type);
        redirect.setAccessible(true);
        var fixture = mock(mixin, CALLS_REAL_METHODS);
        var waterType = net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE;
        var field = net.neoforged.neoforge.registries.DeferredHolder.class.getDeclaredField("holder");
        field.setAccessible(true);
        var original = field.get(waterType);
        field.set(waterType, Holder.direct(water));
        try {
            assertEquals(false, redirect.invoke(fixture, player, water));
            assertEquals(true, redirect.invoke(fixture, player, other));
        } finally {
            field.set(waterType, original);
        }
    }

    private static net.minecraft.core.MappedRegistry<Enchantment> testEnchantments() {
        return new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.ENCHANTMENT,
                com.mojang.serialization.Lifecycle.stable());
    }

    private static Holder<Enchantment> addTestEnchantment(net.minecraft.core.MappedRegistry<Enchantment> registry,
                                                           ResourceKey<Enchantment> key,
                                                           net.minecraft.world.entity.EquipmentSlotGroup slot) {
        var supported = net.minecraft.core.HolderSet.direct(Items.BOW.builtInRegistryHolder());
        var definition = Enchantment.definition(supported, 1, 3, Enchantment.constantCost(1), Enchantment.constantCost(50), 1, slot);
        return registry.register(key, new Enchantment(net.minecraft.network.chat.Component.literal(key.location().getPath()),
                definition, net.minecraft.core.HolderSet.direct(), net.minecraft.core.component.DataComponentMap.EMPTY),
                net.minecraft.core.RegistrationInfo.BUILT_IN);
    }

    @Test
    void waterpierce() throws ReflectiveOperationException {
        var registry = testEnchantments();
        var enchantment = addTestEnchantment(registry, WATERPIERCE, net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
        var access = new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(List.of(registry.freeze()));
        var arrow = mock(net.minecraft.world.entity.projectile.AbstractArrow.class);
        var bow = new ItemStack(Items.BOW);
        when(arrow.getWeaponItem()).thenReturn(bow);
        when(arrow.registryAccess()).thenReturn(access);
        var mixin = Class.forName("com.example.customenchants.mixin.AbstractArrowMixin");
        var inertia = mixin.getDeclaredMethod("nexusEnchanting$waterInertia", net.minecraft.world.entity.projectile.AbstractArrow.class,
                float.class);
        inertia.setAccessible(true);
        assertEquals(0.6f, inertia.invoke(null, arrow, 0.6f));
        bow.enchant(enchantment, 3);
        assertEquals(1f, inertia.invoke(null, arrow, 0.6f));
    }

    @Test
    void nexus_resonance() {
        equipped(NEXUS_RESONANCE, 1);
        var registry = testEnchantments();
        var enchantment = addTestEnchantment(registry, AQUATIC_VISION, net.minecraft.world.entity.EquipmentSlotGroup.HEAD);
        registry.freeze();
        var helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(enchantment, 1);
        when(player.getItemBySlot(EquipmentSlot.OFFHAND)).thenReturn(helmet);
        var handler = new NexusThemeEnchantmentHandler();
        var tick = new PlayerTickEvent.Pre(player);
        handler.onPlayerTick(tick);
        verify(player, never()).addEffect(any());
        when(player.getItemBySlot(EquipmentSlot.HEAD)).thenReturn(helmet);
        Config.ENABLE_NEXUS_RESONANCE.set(false);
        try {
            handler.onPlayerTick(tick);
            verify(player, never()).addEffect(any());
        } finally {
            Config.ENABLE_NEXUS_RESONANCE.set(true);
        }
        handler.onPlayerTick(tick);
        addedEffect(player, MobEffects.WATER_BREATHING, 60, 0);
    }
}
