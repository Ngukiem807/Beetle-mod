package com.example.beetle.data;

import com.example.beetle.BeetleContent;
import net.minecraft.world.item.ItemStack;
import com.example.beetle.net.Notify;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Records;
import com.example.beetle.core.Species;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Kỷ lục của từng người chơi, lưu cùng thế giới. Chỉ dùng ở server. */
public class RecordStore extends SavedData {
    private static final String NAME = "beetlebreeding_records";
    private final Map<UUID, CompoundTag> players = new HashMap<>();

    private static RecordStore of(Player player) {
        return player.getServer().overworld().getDataStorage()
                .computeIfAbsent(RecordStore::load, RecordStore::new, NAME);
    }

    private static RecordStore load(CompoundTag tag) {
        RecordStore store = new RecordStore();
        for (String key : tag.getAllKeys()) store.players.put(UUID.fromString(key), tag.getCompound(key));
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        players.forEach((id, t) -> tag.put(id.toString(), t));
        return tag;
    }

    /** Bản sao kỷ lục để gửi cho client qua item sổ tay. */
    public static CompoundTag snapshot(Player player) {
        return of(player).players.getOrDefault(player.getUUID(), new CompoundTag()).copy();
    }

    private void put(Player player, Records records) {
        CompoundTag tag = new CompoundTag();
        records.save(tag);
        players.put(player.getUUID(), tag);
        setDirty();
    }

    private static Records read(RecordStore store, Player player) {
        return Records.load(store.players.getOrDefault(player.getUUID(), new CompoundTag()));
    }

    /** Đánh dấu đã gặp loài (bắt bằng vợt). */
    public static void see(Player player, Species species) {
        if (player.level().isClientSide) return;
        RecordStore store = of(player);
        Records records = read(store, player);
        if (records.see(species)) {
            store.put(player, records);
            say(player, "Sổ tay: loài mới " + species.vi + " (" + records.seenCount() + "/80).");
        }
    }

    /** Ghi một lần cân/đo và báo nếu phá kỷ lục. */
    public static void submit(Player player, BeetleData b) {
        if (player.level().isClientSide || b == null) return;
        RecordStore store = of(player);
        Records records = read(store, player);
        boolean fresh = records.get(b.species) == null;
        boolean best = records.submit(b);
        if (!best && !fresh) return;
        store.put(player, records);
        if (best) {
            say(player, b.stage.isImago()
                    ? String.format(Locale.ROOT, "KỶ LỤC MỚI: %s %.1f mm!", b.species.vi, b.sizeMm)
                    : String.format(Locale.ROOT, "KỶ LỤC MỚI: ấu trùng %s %.1f g!", b.species.vi, b.weight));
        }
    }

    private static void say(Player player, String text) {
        Notify.toast(player, "Sổ tay", text, new ItemStack(BeetleContent.ENCYCLOPEDIA.get()));
    }
}
