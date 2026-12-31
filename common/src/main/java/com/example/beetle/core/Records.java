package com.example.beetle.core;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/** Kỷ lục cá nhân: chiều dài đực/cái và cân ấu trùng lớn nhất của từng loài đã đo. */
public final class Records {
    public static final class Entry {
        public double male, female, weight;
    }

    private final Map<Species, Entry> entries = new EnumMap<>(Species.class);

    /** @return null nếu chưa gặp loài này */
    public Entry get(Species s) { return entries.get(s); }
    public int seenCount() { return entries.size(); }

    /** Ghi nhận đã gặp. @return true nếu là loài mới */
    public boolean see(Species s) {
        if (entries.containsKey(s)) return false;
        entries.put(s, new Entry());
        return true;
    }

    /** Ghi một lần đo. @return true nếu phá kỷ lục chiều dài hoặc cân */
    public boolean submit(BeetleData b) {
        see(b.species);
        Entry e = entries.get(b.species);
        if (b.stage.isImago() && b.sizeMm > 0) {
            if (b.sex == BeetleData.Sex.MALE && b.sizeMm > e.male) {
                e.male = b.sizeMm;
                return true;
            }
            if (b.sex == BeetleData.Sex.FEMALE && b.sizeMm > e.female) {
                e.female = b.sizeMm;
                return true;
            }
        } else if (b.stage.isFeedingLarva() && b.weight > e.weight + 0.05) {
            e.weight = b.weight;
            return true;
        }
        return false;
    }

    public void save(CompoundTag tag) {
        entries.forEach((s, e) -> {
            CompoundTag t = new CompoundTag();
            t.putDouble("M", e.male);
            t.putDouble("F", e.female);
            t.putDouble("W", e.weight);
            tag.put(s.name(), t);
        });
    }

    public static Records load(CompoundTag tag) {
        Records out = new Records();
        for (Species s : Species.values()) {
            if (!tag.contains(s.name())) continue;
            CompoundTag t = tag.getCompound(s.name());
            Entry e = new Entry();
            e.male = t.getDouble("M");
            e.female = t.getDouble("F");
            e.weight = t.getDouble("W");
            out.entries.put(s, e);
        }
        return out;
    }
}
