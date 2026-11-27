package ro.mooncity.moonrp.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.mooncity.moonrp.MoonRP;
import ro.mooncity.moonrp.Network;

@Mod.EventBusSubscriber(modid = MoonRP.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        while (ClientKeys.SELL.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new SellScreen());
        }
        while (ClientKeys.ACCEPT.consumeClick()) respond(true);
        while (ClientKeys.DENY.consumeClick()) respond(false);
    }

    private static void respond(boolean accept) {
        if (!ClientState.offerActive(System.currentTimeMillis())) return;
        Network.CH.sendToServer(new Network.OfferResponse(ClientState.offerId, accept));
        ClientState.offerId = null;
    }
}
