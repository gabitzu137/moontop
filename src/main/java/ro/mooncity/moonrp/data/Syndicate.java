package ro.mooncity.moonrp.data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public class Syndicate {
    public final String name;
    public UUID leader;
    /** uuid -> nume jucator */
    public final Map<UUID, String> members = new LinkedHashMap<>();

    public Syndicate(String name, UUID leader) {
        this.name = name;
        this.leader = leader;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putUUID("leader", leader);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, String> e : members.entrySet()) {
            CompoundTag m = new CompoundTag();
            m.putUUID("id", e.getKey());
            m.putString("n", e.getValue());
            list.add(m);
        }
        t.put("members", list);
        return t;
    }

    public static Syndicate load(CompoundTag t) {
        Syndicate s = new Syndicate(t.getString("name"), t.getUUID("leader"));
        ListTag list = t.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag m = list.getCompound(i);
            s.members.put(m.getUUID("id"), m.getString("n"));
        }
        return s;
    }
}
