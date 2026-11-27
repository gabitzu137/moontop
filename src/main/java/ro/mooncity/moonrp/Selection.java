package ro.mooncity.moonrp;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import ro.mooncity.moonrp.data.Region;

/** Selectia a doua puncte (pos1/pos2) pentru admini, folosita la case si teritorii. */
public class Selection {
    private static final Map<UUID, BlockPos> P1 = new HashMap<>();
    private static final Map<UUID, BlockPos> P2 = new HashMap<>();
    private static final Map<UUID, String> DIM = new HashMap<>();

    public static String dimOf(ServerPlayer p) {
        return p.level().dimension().location().toString();
    }

    public static void set(ServerPlayer p, int n) {
        UUID id = p.getUUID();
        String dim = dimOf(p);
        if (!dim.equals(DIM.get(id))) {
            P1.remove(id);
            P2.remove(id);
        }
        DIM.put(id, dim);
        if (n == 1) P1.put(id, p.blockPosition());
        else P2.put(id, p.blockPosition());
    }

    /** null daca lipsesc puncte */
    public static Region get(ServerPlayer p) {
        BlockPos a = P1.get(p.getUUID());
        BlockPos b = P2.get(p.getUUID());
        if (a == null || b == null) return null;
        return new Region(DIM.get(p.getUUID()), a.getX(), a.getZ(), b.getX(), b.getZ());
    }
}
