package ro.mooncity.moonrp.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Toate datele MoonRP, salvate in lume. */
public class MoonData extends SavedData {
    public final Map<UUID, Long> balances = new HashMap<>();
    public final List<Announcement> announcements = new ArrayList<>();
    public final Map<String, House> houses = new LinkedHashMap<>();
    public final Map<String, Syndicate> syndicates = new LinkedHashMap<>();
    public final Map<String, Territory> territories = new LinkedHashMap<>();

    public static MoonData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(MoonData::load, MoonData::new, "moonrp");
    }

    public long balance(UUID id) {
        return balances.getOrDefault(id, 0L);
    }

    public void setBalance(UUID id, long value) {
        balances.put(id, Math.max(0L, value));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag bal = new ListTag();
        for (Map.Entry<UUID, Long> e : balances.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", e.getKey());
            t.putLong("v", e.getValue());
            bal.add(t);
        }
        tag.put("balances", bal);

        ListTag ann = new ListTag();
        for (Announcement a : announcements) ann.add(a.save());
        tag.put("announcements", ann);

        ListTag hs = new ListTag();
        for (House h : houses.values()) hs.add(h.save());
        tag.put("houses", hs);

        ListTag ss = new ListTag();
        for (Syndicate s : syndicates.values()) ss.add(s.save());
        tag.put("syndicates", ss);

        ListTag ts = new ListTag();
        for (Territory t : territories.values()) ts.add(t.save());
        tag.put("territories", ts);
        return tag;
    }

    public static MoonData load(CompoundTag tag) {
        MoonData d = new MoonData();
        ListTag bal = tag.getList("balances", Tag.TAG_COMPOUND);
        for (int i = 0; i < bal.size(); i++) {
            CompoundTag t = bal.getCompound(i);
            d.balances.put(t.getUUID("id"), t.getLong("v"));
        }
        ListTag ann = tag.getList("announcements", Tag.TAG_COMPOUND);
        for (int i = 0; i < ann.size(); i++) d.announcements.add(Announcement.load(ann.getCompound(i)));

        ListTag hs = tag.getList("houses", Tag.TAG_COMPOUND);
        for (int i = 0; i < hs.size(); i++) {
            House h = House.load(hs.getCompound(i));
            d.houses.put(h.name.toLowerCase(), h);
        }
        ListTag ss = tag.getList("syndicates", Tag.TAG_COMPOUND);
        for (int i = 0; i < ss.size(); i++) {
            Syndicate s = Syndicate.load(ss.getCompound(i));
            d.syndicates.put(s.name.toLowerCase(), s);
        }
        ListTag ts = tag.getList("territories", Tag.TAG_COMPOUND);
        for (int i = 0; i < ts.size(); i++) {
            Territory t = Territory.load(ts.getCompound(i));
            d.territories.put(t.name.toLowerCase(), t);
        }
        return d;
    }
}
