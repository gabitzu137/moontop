package ro.mooncity.moonrp.client;

import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import ro.mooncity.moonrp.Network;

/** Apelata din pachetele primite de la server. Se incarca doar pe client. */
public class ClientHooks {
    public static void openAnnounce(List<Network.AnnEntry> entries) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AnnounceScreen s) {
            s.setEntries(entries);
        } else {
            mc.setScreen(new AnnounceScreen(entries));
        }
    }

    public static void openSell() {
        Minecraft.getInstance().setScreen(new SellScreen());
    }

    public static void showOffer(UUID id, String text, int seconds) {
        ClientState.setOffer(id, text, seconds);
    }

    public static void showBanner(String text, int seconds) {
        ClientState.addBanner(text, seconds);
    }
}
