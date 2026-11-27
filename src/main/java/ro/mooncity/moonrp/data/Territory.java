package ro.mooncity.moonrp.data;

import net.minecraft.nbt.CompoundTag;

public class Territory {
    public final String name;
    public final Region region;
    /** numele sindicatului care detine teritoriul, "" daca e liber */
    public String syndicate = "";

    public Territory(String name, Region region) {
        this.name = name;
        this.region = region;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.put("region", region.save());
        t.putString("syndicate", syndicate);
        return t;
    }

    public static Territory load(CompoundTag t) {
        Territory x = new Territory(t.getString("name"), Region.load(t.getCompound("region")));
        x.syndicate = t.getString("syndicate");
        return x;
    }
}
