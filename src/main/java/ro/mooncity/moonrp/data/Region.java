package ro.mooncity.moonrp.data;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** Zona dreptunghiulara pe axele X/Z (toata inaltimea). */
public class Region {
    public final String dim;
    public final int minX, minZ, maxX, maxZ;

    public Region(String dim, int x1, int z1, int x2, int z2) {
        this.dim = dim;
        this.minX = Math.min(x1, x2);
        this.maxX = Math.max(x1, x2);
        this.minZ = Math.min(z1, z2);
        this.maxZ = Math.max(z1, z2);
    }

    public boolean contains(String d, BlockPos p) {
        return dim.equals(d) && p.getX() >= minX && p.getX() <= maxX && p.getZ() >= minZ && p.getZ() <= maxZ;
    }

    public boolean overlaps(Region o) {
        return dim.equals(o.dim) && minX <= o.maxX && maxX >= o.minX && minZ <= o.maxZ && maxZ >= o.minZ;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("dim", dim);
        t.putInt("x1", minX);
        t.putInt("z1", minZ);
        t.putInt("x2", maxX);
        t.putInt("z2", maxZ);
        return t;
    }

    public static Region load(CompoundTag t) {
        return new Region(t.getString("dim"), t.getInt("x1"), t.getInt("z1"), t.getInt("x2"), t.getInt("z2"));
    }
}
