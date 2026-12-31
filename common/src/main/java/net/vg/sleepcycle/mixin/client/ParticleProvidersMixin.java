package net.vg.sleepcycle.mixin.client;

import net.minecraft.client.particle.HeartParticle;
import net.minecraft.client.particle.SpriteSet;
import net.vg.sleepcycle.Constants;
import net.vg.sleepcycle.particle.ModParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Registers the sleep Z the way vanilla registers its own particles: a sprite set read from
 * particles/sleep_z.json and the heart particle's movement. The loader particle-provider hooks
 * did not pick it up in testing (Fabric 26.1.2, NeoForge 1.21.1). Vanilla's sprite registration
 * interface is private, so it is found by shape (one method taking a SpriteSet), which works
 * with any mappings.
 */
//? if >=26.1 {
@Mixin(net.minecraft.client.particle.ParticleResources.class)
//? } else {
/*@Mixin(net.minecraft.client.particle.ParticleEngine.class)
*///? }
public abstract class ParticleProvidersMixin {
    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void sleepcycle$registerSleepZ(CallbackInfo ci) {
        if (!ModParticles.SLEEP_Z.isPresent()) return;
        try {
            for (Method register : this.getClass().getDeclaredMethods()) {
                Class<?>[] params = register.getParameterTypes();
                if (params.length != 2 || !params[1].isInterface() || params[1].getDeclaredMethods().length != 1) continue;
                Method create = params[1].getDeclaredMethods()[0];
                if (create.getParameterCount() != 1 || create.getParameterTypes()[0] != SpriteSet.class) continue;
                Object registration = Proxy.newProxyInstance(params[1].getClassLoader(), new Class<?>[]{params[1]}, (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> "sleepcycle sleep_z registration";
                        };
                    }
                    return new HeartParticle.Provider((SpriteSet) args[0]);
                });
                register.setAccessible(true);
                register.invoke(this, ModParticles.SLEEP_Z.get(), registration);
                return;
            }
            Constants.LOGGER.warn("Sleep Z particle: vanilla sprite registration not found");
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOGGER.warn("Sleep Z particle could not be registered", e);
        }
    }
}
