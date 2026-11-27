package ro.mooncity.moonrp.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import ro.mooncity.moonrp.Network;

/** Meniul de vanzare (tasta J): numele jucatorului, itemul din inventar, pretul. */
public class SellScreen extends Screen {
    private static final int CELL = 20;
    private EditBox nameBox;
    private EditBox priceBox;
    private int selected = -1;

    public SellScreen() {
        super(Component.literal("Vinde"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        nameBox = new EditBox(font, cx - 100, height / 2 - 90, 200, 18, Component.literal("Jucator"));
        nameBox.setMaxLength(16);
        nameBox.setHint(Component.literal("Numele jucatorului"));
        addRenderableWidget(nameBox);

        priceBox = new EditBox(font, cx - 100, height / 2 - 66, 200, 18, Component.literal("Pret"));
        priceBox.setMaxLength(9);
        priceBox.setFilter(s -> s.matches("\\d*"));
        priceBox.setHint(Component.literal("Pret ($)"));
        addRenderableWidget(priceBox);

        addRenderableWidget(Button.builder(Component.literal("TRIMITE OFERTA"), b -> send())
                .bounds(cx - 100, height / 2 + 56, 200, 20).build());
    }

    private int gridX() {
        return width / 2 - (9 * CELL) / 2;
    }

    private int gridY() {
        return height / 2 - 40;
    }

    /** x,y pe ecran al celulei de pe randul r, coloana c (r=3 e hotbar-ul) */
    private int cellY(int row) {
        return gridY() + row * CELL + (row == 3 ? 4 : 0);
    }

    private int slotFor(int row, int col) {
        return row == 3 ? col : 9 + row * 9 + col;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, "VINDE UN ITEM", width / 2, height / 2 - 110, 0xFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        ItemStack hovered = ItemStack.EMPTY;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                int slot = slotFor(row, col);
                int x = gridX() + col * CELL;
                int y = cellY(row);
                ItemStack st = mc.player.getInventory().getItem(slot);
                boolean sel = slot == selected;
                g.fill(x, y, x + CELL - 1, y + CELL - 1, sel ? 0xFF3FA34D : 0xFF3A3A3A);
                if (!st.isEmpty()) {
                    g.renderItem(st, x + 1, y + 1);
                    g.renderItemDecorations(font, st, x + 1, y + 1);
                }
                if (mx >= x && mx < x + CELL - 1 && my >= y && my < y + CELL - 1) hovered = st;
            }
        }
        super.render(g, mx, my, pt);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                int x = gridX() + col * CELL;
                int y = cellY(row);
                if (mx >= x && mx < x + CELL - 1 && my >= y && my < y + CELL - 1) {
                    selected = slotFor(row, col);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void msg(String s) {
        if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(s), false);
    }

    private void send() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            msg("Scrie numele jucatorului.");
            return;
        }
        if (selected < 0 || minecraft.player.getInventory().getItem(selected).isEmpty()) {
            msg("Alege un item din inventar.");
            return;
        }
        long price;
        try {
            price = Long.parseLong(priceBox.getValue());
        } catch (NumberFormatException e) {
            msg("Scrie un pret valid.");
            return;
        }
        if (price < 1) {
            msg("Scrie un pret valid.");
            return;
        }
        Network.CH.sendToServer(new Network.SellRequest(name, selected, price));
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
