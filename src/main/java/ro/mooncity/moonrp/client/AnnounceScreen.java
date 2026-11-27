package ro.mooncity.moonrp.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ro.mooncity.moonrp.Announcements;
import ro.mooncity.moonrp.Network;

/** Meniul de anunturi: istoric in stanga, formular de trimitere in dreapta. */
public class AnnounceScreen extends Screen {
    private List<Network.AnnEntry> entries;
    private EditBox box;
    private int scroll = 0;

    public AnnounceScreen(List<Network.AnnEntry> entries) {
        super(Component.literal("Anunturi"));
        this.entries = entries;
    }

    public void setEntries(List<Network.AnnEntry> entries) {
        this.entries = entries;
        this.scroll = 0;
        if (box != null) box.setValue("");
    }

    private int leftX() {
        return 10;
    }

    private int colW() {
        return width / 2 - 15;
    }

    private int rightX() {
        return width / 2 + 5;
    }

    private int listTop() {
        return 30;
    }

    private int listBottom() {
        return height - 10;
    }

    @Override
    protected void init() {
        int rw = width - 10 - rightX();
        box = new EditBox(font, rightX() + 10, 44, rw - 20, 20, Component.literal("Anunt"));
        box.setMaxLength(120);
        box.setHint(Component.literal("Scrie anuntul..."));
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("TRIMITE - " + Announcements.COST + "$"), b -> {
            String t = box.getValue().trim();
            if (!t.isEmpty()) Network.CH.sendToServer(new Network.AnnounceSend(t));
        }).bounds(rightX() + 10, 72, rw - 20, 20).build());
    }

    private int entryHeight(Network.AnnEntry e) {
        int lines = font.split(Component.literal(e.text()), colW() - 20).size();
        return 14 + lines * 10 + 8;
    }

    private int contentHeight() {
        int sum = 0;
        for (Network.AnnEntry e : entries) sum += entryHeight(e);
        return sum;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xFF8A5222);
        g.fill(width / 2 - 1, 10, width / 2 + 1, height - 10, 0x66FFFFFF);

        g.drawCenteredString(font, "ANUNTURI RECENTE", leftX() + colW() / 2, 12, 0xFFFFFF);
        g.drawCenteredString(font, "ANUNT", rightX() + (width - 10 - rightX()) / 2, 12, 0xFFFFFF);

        // lista din stanga
        g.fill(leftX(), listTop(), leftX() + colW(), listBottom(), 0xCC1E1008);
        g.enableScissor(leftX(), listTop(), leftX() + colW(), listBottom());
        int y = listTop() + 4 - scroll;
        for (Network.AnnEntry e : entries) {
            List<FormattedCharSequence> lines = font.split(Component.literal(e.text()), colW() - 20);
            int h = 14 + lines.size() * 10 + 8;
            g.fill(leftX() + 4, y, leftX() + colW() - 4, y + h - 4, 0xAA2A1608);
            g.drawString(font, e.author(), leftX() + 10, y + 4, 0xFFFFFF);
            g.drawString(font, e.time(), leftX() + colW() - 10 - font.width(e.time()), y + 4, 0xBBBBBB);
            int ty = y + 16;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, leftX() + 10, ty, 0xFFFFFF);
                ty += 10;
            }
            y += h;
        }
        g.disableScissor();

        // panoul din dreapta
        g.fill(rightX(), listTop(), width - 10, 110, 0xCC1E1008);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int max = Math.max(0, contentHeight() - (listBottom() - listTop() - 8));
        scroll = (int) Math.max(0, Math.min(max, scroll - delta * 16));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
