package ro.mooncity.moonrp.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.mooncity.moonrp.MoonRP;

@Mod.EventBusSubscriber(modid = MoonRP.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        e.register(ClientKeys.SELL);
        e.register(ClientKeys.ACCEPT);
        e.register(ClientKeys.DENY);
    }

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("moonrp_overlay", ClientOverlay::render);
    }
}
