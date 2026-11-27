package ro.mooncity.moonrp;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.mooncity.moonrp.client.ClientHooks;

public class Network {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MoonRP.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static int nextId = 0;

    public static void init() {
        CH.registerMessage(nextId++, SellRequest.class, SellRequest::encode, SellRequest::decode, SellRequest::handle);
        CH.registerMessage(nextId++, OfferResponse.class, OfferResponse::encode, OfferResponse::decode, OfferResponse::handle);
        CH.registerMessage(nextId++, AnnounceSend.class, AnnounceSend::encode, AnnounceSend::decode, AnnounceSend::handle);
        CH.registerMessage(nextId++, OpenAnnounce.class, OpenAnnounce::encode, OpenAnnounce::decode, OpenAnnounce::handle);
        CH.registerMessage(nextId++, OpenSell.class, OpenSell::encode, OpenSell::decode, OpenSell::handle);
        CH.registerMessage(nextId++, OfferShow.class, OfferShow::encode, OfferShow::decode, OfferShow::handle);
        CH.registerMessage(nextId++, Banner.class, Banner::encode, Banner::decode, Banner::handle);
    }

    public record AnnEntry(String author, String time, String text) {}

    // ---------- client -> server ----------

    /** Jucatorul vrea sa vanda itemul din slotul `slot` lui `target` pentru `price`. */
    public static class SellRequest {
        final String target;
        final int slot;
        final long price;

        public SellRequest(String target, int slot, long price) {
            this.target = target;
            this.slot = slot;
            this.price = price;
        }

        static void encode(SellRequest m, FriendlyByteBuf b) {
            b.writeUtf(m.target, 32);
            b.writeVarInt(m.slot);
            b.writeLong(m.price);
        }

        static SellRequest decode(FriendlyByteBuf b) {
            return new SellRequest(b.readUtf(32), b.readVarInt(), b.readLong());
        }

        static void handle(SellRequest m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p != null) Offers.create(p, m.target, m.slot, m.price);
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Cumparatorul accepta sau refuza oferta. */
    public static class OfferResponse {
        final UUID id;
        final boolean accept;

        public OfferResponse(UUID id, boolean accept) {
            this.id = id;
            this.accept = accept;
        }

        static void encode(OfferResponse m, FriendlyByteBuf b) {
            b.writeUUID(m.id);
            b.writeBoolean(m.accept);
        }

        static OfferResponse decode(FriendlyByteBuf b) {
            return new OfferResponse(b.readUUID(), b.readBoolean());
        }

        static void handle(OfferResponse m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p != null) Offers.respond(p, m.id, m.accept);
            });
            c.get().setPacketHandled(true);
        }
    }

    /** Trimite un anunt (costa bani). */
    public static class AnnounceSend {
        final String text;

        public AnnounceSend(String text) {
            this.text = text;
        }

        static void encode(AnnounceSend m, FriendlyByteBuf b) {
            b.writeUtf(m.text, 200);
        }

        static AnnounceSend decode(FriendlyByteBuf b) {
            return new AnnounceSend(b.readUtf(200));
        }

        static void handle(AnnounceSend m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p != null) Announcements.post(p, m.text);
            });
            c.get().setPacketHandled(true);
        }
    }

    // ---------- server -> client ----------

    public static class OpenAnnounce {
        final List<AnnEntry> entries;

        public OpenAnnounce(List<AnnEntry> entries) {
            this.entries = entries;
        }

        static void encode(OpenAnnounce m, FriendlyByteBuf b) {
            b.writeVarInt(m.entries.size());
            for (AnnEntry e : m.entries) {
                b.writeUtf(e.author(), 32);
                b.writeUtf(e.time(), 32);
                b.writeUtf(e.text(), 200);
            }
        }

        static OpenAnnounce decode(FriendlyByteBuf b) {
            int n = b.readVarInt();
            List<AnnEntry> list = new ArrayList<>();
            for (int i = 0; i < n; i++) list.add(new AnnEntry(b.readUtf(32), b.readUtf(32), b.readUtf(200)));
            return new OpenAnnounce(list);
        }

        static void handle(OpenAnnounce m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openAnnounce(m.entries)));
            c.get().setPacketHandled(true);
        }
    }

    public static class OpenSell {
        public OpenSell() {}

        static void encode(OpenSell m, FriendlyByteBuf b) {}

        static OpenSell decode(FriendlyByteBuf b) {
            return new OpenSell();
        }

        static void handle(OpenSell m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openSell()));
            c.get().setPacketHandled(true);
        }
    }

    /** Popup-ul de oferta primit de cumparator. */
    public static class OfferShow {
        final UUID id;
        final String text;
        final int seconds;

        public OfferShow(UUID id, String text, int seconds) {
            this.id = id;
            this.text = text;
            this.seconds = seconds;
        }

        static void encode(OfferShow m, FriendlyByteBuf b) {
            b.writeUUID(m.id);
            b.writeUtf(m.text, 200);
            b.writeVarInt(m.seconds);
        }

        static OfferShow decode(FriendlyByteBuf b) {
            return new OfferShow(b.readUUID(), b.readUtf(200), b.readVarInt());
        }

        static void handle(OfferShow m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.showOffer(m.id, m.text, m.seconds)));
            c.get().setPacketHandled(true);
        }
    }

    /** Banda de anunt afisata sus la mijloc. */
    public static class Banner {
        final String text;
        final int seconds;

        public Banner(String text, int seconds) {
            this.text = text;
            this.seconds = seconds;
        }

        static void encode(Banner m, FriendlyByteBuf b) {
            b.writeUtf(m.text, 250);
            b.writeVarInt(m.seconds);
        }

        static Banner decode(FriendlyByteBuf b) {
            return new Banner(b.readUtf(250), b.readVarInt());
        }

        static void handle(Banner m, Supplier<NetworkEvent.Context> c) {
            c.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.showBanner(m.text, m.seconds)));
            c.get().setPacketHandled(true);
        }
    }
}
