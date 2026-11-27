package ro.mooncity.moonrp.data;

import net.minecraft.nbt.CompoundTag;

public class Announcement {
    public final String author;
    public final String time;
    public final String text;

    public Announcement(String author, String time, String text) {
        this.author = author;
        this.time = time;
        this.text = text;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("author", author);
        t.putString("time", time);
        t.putString("text", text);
        return t;
    }

    public static Announcement load(CompoundTag t) {
        return new Announcement(t.getString("author"), t.getString("time"), t.getString("text"));
    }
}
