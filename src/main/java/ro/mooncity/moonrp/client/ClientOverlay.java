package ro.mooncity.moonrp.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Deseneaza banda de anunt (sus) si popup-ul de oferta (jos). */
public class ClientOverlay {
    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long now = System.currentTimeMillis();

        // ---- banda de anunt, sus la mijloc
        ClientState.BannerData b = ClientState.currentBanner(now);
        if (b != null) {
            int bw = Math.min(w - 20, mc.font.width(b.text) + 40);
            int x = (w - bw) / 2;
            int y = 12;
            g.fill(x, y, x + bw, y + 24, 0xE0000000);
            float frac = Math.max(0f, Math.min(1f, (b.end - now) / (float) (b.end - b.start)));
            g.fill(x, y + 24, x + (int) (bw * frac), y + 27, 0xFFE01010);
            String t = mc.font.plainSubstrByWidth(b.text, bw - 20);
            g.drawCenteredString(mc.font, t, w / 2, y + 8, 0xFFFFFF);
        }

        // ---- oferta de vanzare, jos
        if (ClientState.offerActive(now)) {
            int bw = Math.min(w - 20, 480);
            int x = (w - bw) / 2;
            int y = h - 90;
            int btnW = 78;
            int textW = bw - 2 * btnW - 30;
            g.fill(x, y, x + bw, y + 30, 0xF0000000);
            float frac = Math.max(0f, Math.min(1f, (ClientState.offerEnd - now) / (float) (ClientState.offerEnd - ClientState.offerStart)));
            g.fill(x, y + 30, x + (int) (bw * frac), y + 33, 0xFFE01010);

            String t = mc.font.plainSubstrByWidth(ClientState.offerText, textW);
            g.drawString(mc.font, t, x + 10, y + 11, 0xFFFFFF);

            int ax = x + bw - 2 * btnW - 14;
            g.fill(ax, y + 5, ax + btnW, y + 25, 0xFF22C55E);
            g.drawCenteredString(mc.font, "[Y] ACCEPT", ax + btnW / 2, y + 11, 0xFFFFFF);
            int dx = x + bw - btnW - 6;
            g.fill(dx, y + 5, dx + btnW, y + 25, 0xFFE11D2E);
            g.drawCenteredString(mc.font, "[N] DENY", dx + btnW / 2, y + 11, 0xFFFFFF);
        }
    }
}
