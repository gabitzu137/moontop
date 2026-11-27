package ro.mooncity.moonrp.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Starea afisata pe ecran (banda de anunt + popup-ul de oferta). */
public class ClientState {
    public static class BannerData {
        public final String text;
        public long start;
        public long end;
        public final int seconds;

        BannerData(String text, int seconds) {
            this.text = text;
            this.seconds = seconds;
        }
    }

    private static final Deque<BannerData> QUEUE = new ArrayDeque<>();
    private static BannerData current;

    public static UUID offerId;
    public static String offerText = "";
    public static long offerStart;
    public static long offerEnd;

    public static void addBanner(String text, int seconds) {
        QUEUE.add(new BannerData(text, seconds));
    }

    /** Bannerul care trebuie desenat acum (sau null). */
    public static BannerData currentBanner(long now) {
        if (current != null && now > current.end) current = null;
        if (current == null) {
            current = QUEUE.poll();
            if (current != null) {
                current.start = now;
                current.end = now + current.seconds * 1000L;
            }
        }
        return current;
    }

    public static void setOffer(UUID id, String text, int seconds) {
        offerId = id;
        offerText = text;
        offerStart = System.currentTimeMillis();
        offerEnd = offerStart + seconds * 1000L;
    }

    public static boolean offerActive(long now) {
        return offerId != null && now <= offerEnd;
    }
}
