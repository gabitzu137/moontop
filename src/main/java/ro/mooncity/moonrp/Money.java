package ro.mooncity.moonrp;

import net.minecraft.server.level.ServerPlayer;
import ro.mooncity.moonrp.data.MoonData;

/**
 * Economia interna MoonRP. Toate sistemele iau/dau bani doar prin aceasta clasa,
 * deci mai tarziu se poate lega de alt mod de bani schimband doar fisierul asta.
 */
public class Money {
    public static long get(ServerPlayer p) {
        return MoonData.get(p.server).balance(p.getUUID());
    }

    public static void add(ServerPlayer p, long amount) {
        MoonData d = MoonData.get(p.server);
        d.setBalance(p.getUUID(), d.balance(p.getUUID()) + amount);
    }

    public static boolean take(ServerPlayer p, long amount) {
        MoonData d = MoonData.get(p.server);
        long cur = d.balance(p.getUUID());
        if (cur < amount) return false;
        d.setBalance(p.getUUID(), cur - amount);
        return true;
    }

    public static void set(ServerPlayer p, long amount) {
        MoonData.get(p.server).setBalance(p.getUUID(), amount);
    }

    /** 1234567 -> 1.234.567 */
    public static String fmt(long v) {
        String s = Long.toString(Math.abs(v));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) out.append('.');
            out.append(s.charAt(i));
        }
        return (v < 0 ? "-" : "") + out;
    }
}
