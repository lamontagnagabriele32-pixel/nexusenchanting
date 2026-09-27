package com.example.customenchants.particle;

import com.example.customenchants.CustomEnchantsMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, CustomEnchantsMod.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHTNING_SPARK =
            PARTICLE_TYPES.register("lightning_spark", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIFE_DRAIN =
            PARTICLE_TYPES.register("life_drain", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHADOW_SMOKE =
            PARTICLE_TYPES.register("shadow_smoke", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEMPORAL_RIFT =
            PARTICLE_TYPES.register("temporal_rift", () -> new SimpleParticleType(false));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_MOTE =
            PARTICLE_TYPES.register("void_mote", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
