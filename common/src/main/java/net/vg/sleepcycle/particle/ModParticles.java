package net.vg.sleepcycle.particle;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.vg.sleepcycle.Constants;

/** The small "Z" above sleepers. Drawn with vanilla's heart particle behaviour (drifts up, short-lived). */
public final class ModParticles {
    private ModParticles() {}

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Constants.MOD_ID, Registries.PARTICLE_TYPE);

    public static final RegistrySupplier<SimpleParticleType> SLEEP_Z = PARTICLES.register("sleep_z", () -> new SimpleParticleType(false) {});

    public static void register() {
        PARTICLES.register();
    }
}
