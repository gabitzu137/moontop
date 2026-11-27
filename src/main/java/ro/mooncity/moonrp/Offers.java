package ro.mooncity.moonrp;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

/** Sistemul de vanzare intre jucatori: oferta -> popup la cumparator -> accept/refuz. */
public class Offers {
    private static final long LIFETIME_MS = 30_000L;
    private static final long MAX_PRICE = 1_000_000_000L;

    private static class Offer {
        final UUID id = UUID.randomUUID();
        UUID seller;
        UUID buyer;
        ItemStack stack;
        int slot;
        long price;
        long expires;
    }

    /** o singura oferta activa per cumparator */
    private static final Map<UUID, Offer> BY_BUYER = new HashMap<>();

    private static void tell(ServerPlayer p, String s) {
        p.sendSystemMessage(Component.literal(s));
    }

    public static void create(ServerPlayer seller, String targetName, int slot, long price) {
        if (price < 1 || price > MAX_PRICE) {
            tell(seller, "Pret invalid (1 - " + Money.fmt(MAX_PRICE) + ").");
            return;
        }
        ServerPlayer buyer = seller.server.getPlayerList().getPlayerByName(targetName);
        if (buyer == null) {
            tell(seller, "Jucatorul '" + targetName + "' nu este online.");
            return;
        }
        if (buyer == seller) {
            tell(seller, "Nu poti sa-ti vinzi tie.");
            return;
        }
        if (slot < 0 || slot >= 36) return;
        ItemStack st = seller.getInventory().getItem(slot);
        if (st.isEmpty()) {
            tell(seller, "Slotul ales este gol.");
            return;
        }

        Offer o = new Offer();
        o.seller = seller.getUUID();
        o.buyer = buyer.getUUID();
        o.stack = st.copy();
        o.slot = slot;
        o.price = price;
        o.expires = System.currentTimeMillis() + LIFETIME_MS;
        BY_BUYER.put(buyer.getUUID(), o);

        String what = (st.getCount() > 1 ? st.getCount() + "x " : "") + st.getHoverName().getString();
        String text = seller.getGameProfile().getName() + " vrea sa iti vanda " + what + " pt " + Money.fmt(price) + "$";
        Network.CH.send(PacketDistributor.PLAYER.with(() -> buyer),
                new Network.OfferShow(o.id, text, (int) (LIFETIME_MS / 1000)));
        tell(seller, "Oferta a fost trimisa catre " + buyer.getGameProfile().getName() + ".");
    }

    public static void respond(ServerPlayer buyer, UUID id, boolean accept) {
        Offer o = BY_BUYER.get(buyer.getUUID());
        if (o == null || !o.id.equals(id)) return;
        BY_BUYER.remove(buyer.getUUID());

        ServerPlayer seller = buyer.server.getPlayerList().getPlayer(o.seller);

        if (System.currentTimeMillis() > o.expires) {
            tell(buyer, "Oferta a expirat.");
            return;
        }
        if (!accept) {
            if (seller != null) tell(seller, buyer.getGameProfile().getName() + " a refuzat oferta.");
            return;
        }
        if (seller == null) {
            tell(buyer, "Vanzatorul nu mai este online.");
            return;
        }
        ItemStack cur = seller.getInventory().getItem(o.slot);
        if (!ItemStack.matches(cur, o.stack)) {
            tell(buyer, "Itemul nu mai este disponibil.");
            tell(seller, "Oferta a esuat: itemul si-a schimbat locul sau cantitatea.");
            return;
        }
        if (Money.get(buyer) < o.price) {
            tell(buyer, "Nu ai destui bani (" + Money.fmt(o.price) + "$).");
            tell(seller, buyer.getGameProfile().getName() + " nu are destui bani.");
            return;
        }

        seller.getInventory().setItem(o.slot, ItemStack.EMPTY);
        Money.take(buyer, o.price);
        Money.add(seller, o.price);
        ItemStack give = o.stack.copy();
        if (!buyer.getInventory().add(give)) buyer.drop(give, false);

        tell(buyer, "Ai cumparat " + o.stack.getHoverName().getString() + " cu " + Money.fmt(o.price) + "$.");
        tell(seller, "Ai vandut " + o.stack.getHoverName().getString() + " si ai primit " + Money.fmt(o.price) + "$.");
    }

    /** Apelata o data pe secunda: sterge ofertele expirate. */
    public static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Offer>> it = BY_BUYER.entrySet().iterator();
        while (it.hasNext()) {
            Offer o = it.next().getValue();
            if (now > o.expires) {
                it.remove();
                ServerPlayer seller = server.getPlayerList().getPlayer(o.seller);
                if (seller != null) tell(seller, "Oferta ta a expirat fara raspuns.");
            }
        }
    }
}
