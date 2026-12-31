package net.vg.sleepcycle.mixin;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.vg.sleepcycle.world.AbandonedCamp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Abandoned camps are placed right after vanilla decorates a chunk (prototype worldgen). */
@Mixin(ChunkGenerator.class)
public abstract class ChunkDecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void sleepcycle$abandonedCamp(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        AbandonedCamp.decorate(level, chunk);
    }
}
