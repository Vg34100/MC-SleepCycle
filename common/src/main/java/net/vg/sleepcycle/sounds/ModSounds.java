package net.vg.sleepcycle.sounds;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.vg.sleepcycle.Constants;

public class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Constants.MOD_ID, Registries.SOUND_EVENT);

    public static final RegistrySupplier<SoundEvent> WELL_RESTED_SOUND = registerSoundEvent("well_rested");
    public static final RegistrySupplier<SoundEvent> TIRED_SOUND = registerSoundEvent("tired");
    // Vanilla sounds re-pitched or layered in sounds.json, each with its own subtitle.
    public static final RegistrySupplier<SoundEvent> BAG_RUSTLE = registerSoundEvent("block.sleeping_bag.rustle");
    public static final RegistrySupplier<SoundEvent> RESTED_CHIME = registerSoundEvent("entity.player.rested_chime");
    public static final RegistrySupplier<SoundEvent> SIGH = registerSoundEvent("entity.player.sigh");
    public static final RegistrySupplier<SoundEvent> YAWN = registerSoundEvent("entity.player.yawn");
    public static final RegistrySupplier<SoundEvent> SNORE = registerSoundEvent("entity.player.snore");
    public static final RegistrySupplier<SoundEvent> NIGHT_AMBIENCE = registerSoundEvent("ambient.sleep.night");
    public static final RegistrySupplier<SoundEvent> DAWN_CHORUS = registerSoundEvent("ambient.sleep.dawn_chorus");

    private static RegistrySupplier<SoundEvent> registerSoundEvent(String name) {
        Identifier id = net.vg.sleepcycle.util.ModIds.id(name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
        SOUND_EVENTS.register();
        Constants.LOGGER.info("Registering Sounds for " + Constants.MOD_ID);
    }
}