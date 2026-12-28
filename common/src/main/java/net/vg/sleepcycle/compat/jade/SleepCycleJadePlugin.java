package net.vg.sleepcycle.compat.jade;

import net.vg.sleepcycle.block.SleepingBagBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Optional Jade look-at tooltip for sleeping bags. Never loaded without Jade. */
@WailaPlugin
public final class SleepCycleJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SleepingBagTooltip.INSTANCE, SleepingBagBlock.class);
    }
}
