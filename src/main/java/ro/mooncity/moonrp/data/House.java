package ro.mooncity.moonrp.data;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public class House {
    public final String name;
    public final long price;
    public final Region region;
    public UUID owner;            // null = de vanzare
    public String ownerName = "";
    public final Set<UUID> trusted = new HashSet<>();

    public House(String name, long price, Region region) {
        this.name = name;
        this.price = price;
        this.region = region;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putLong("price", price);
        t.put("region", region.save());
        if (owner != null) t.putUUID("owner", owner);
        t.putString("ownerName", ownerName);
        ListTag list = new ListTag();
        for (UUID u : trusted) {
            CompoundTag e = new CompoundTag();
            e.putUUID("id", u);
            list.add(e);
        }
        t.put("trusted", list);
        return t;
    }

    public static House load(CompoundTag t) {
        House h = new House(t.getString("name"), t.getLong("price"), Region.load(t.getCompound("region")));
        if (t.hasUUID("owner")) h.owner = t.getUUID("owner");
        h.ownerName = t.getString("ownerName");
        ListTag list = t.getList("trusted", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) h.trusted.add(list.getCompound(i).getUUID("id"));
        return h;
    }
}
