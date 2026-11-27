package ro.mooncity.moonrp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import ro.mooncity.moonrp.data.Announcement;
import ro.mooncity.moonrp.data.MoonData;

public class Announcements {
    public static final long COST = 50L;
    private static final int MAX_LEN = 120;
    private static final int KEEP = 200;
    private static final int SHOWN = 40;

    private static String now() {
        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
        f.setTimeZone(TimeZone.getTimeZone("Europe/Bucharest"));
        return f.format(new Date());
    }

    /** Trimite istoricul (cele mai noi primele) si deschide ecranul de anunturi. */
    public static void sendHistoryTo(ServerPlayer p) {
        MoonData d = MoonData.get(p.server);
        List<Network.AnnEntry> list = new ArrayList<>();
        for (int i = d.announcements.size() - 1; i >= 0 && list.size() < SHOWN; i--) {
            Announcement a = d.announcements.get(i);
            list.add(new Network.AnnEntry(a.author, a.time, a.text));
        }
        Network.CH.send(PacketDistributor.PLAYER.with(() -> p), new Network.OpenAnnounce(list));
    }

    /** Un jucator plateste COST si anuntul apare la toti. */
    public static void post(ServerPlayer p, String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            p.sendSystemMessage(Component.literal("Anuntul este gol."));
            return;
        }
        if (text.length() > MAX_LEN) text = text.substring(0, MAX_LEN);
        if (!Money.take(p, COST)) {
            p.sendSystemMessage(Component.literal("Nu ai destui bani. Un anunt costa " + COST + "$."));
            return;
        }
        store(p.server, p.getGameProfile().getName(), text);
        broadcast(p.server, p.getGameProfile().getName() + ": " + text);
        sendHistoryTo(p);
    }

    /** Anunt de la admin, gratis. */
    public static void postFree(ServerPlayer admin, String text) {
        String t = text.trim();
        if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN);
        store(admin.server, admin.getGameProfile().getName(), t);
        broadcast(admin.server, t);
    }

    private static void store(net.minecraft.server.MinecraftServer server, String author, String text) {
        MoonData d = MoonData.get(server);
        d.announcements.add(new Announcement(author, now(), text));
        while (d.announcements.size() > KEEP) d.announcements.remove(0);
        d.setDirty();
    }

    private static void broadcast(net.minecraft.server.MinecraftServer server, String text) {
        Network.CH.send(PacketDistributor.ALL.noArg(), new Network.Banner(text, 12));
    }
}
