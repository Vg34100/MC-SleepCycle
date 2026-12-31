package net.vg.sleepcycle.fabric.client;

import net.fabricmc.api.ClientModInitializer;

public final class SleepCycleFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.vg.sleepcycle.client.SleepFeel.registerParticles();
        net.vg.sleepcycle.client.SleepFeel.init();
    }
}
