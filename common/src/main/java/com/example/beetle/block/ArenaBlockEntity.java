package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Stage;
import com.example.beetle.core.Sumo;
import com.example.beetle.item.BeetleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Khúc gỗ đấu sumo: đặt hai con trưởng thành, 10 giây sau phân thắng bại. */
public class ArenaBlockEntity extends BeetleBlockEntity {
    public static final int BOUT_TICKS = 200;

    private final List<BeetleData> fighters = new ArrayList<>();
    private final Random rng = new Random();
    private long start = -1;
    private int winner = -1;

    public ArenaBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.ARENA_BE.get(), pos, state);
    }

    public List<BeetleData> fighters() { return fighters; }
    public long start() { return start; }
    public int winner() { return winner; }
    private boolean fighting() { return start >= 0 && winner < 0; }

    @Override
    public void serverTick() {
        if (!fighting()) return;
        long t = level.getGameTime() - start;
        if (t % 25 == 0) level.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6f, 1.6f);
        if (t == BOUT_TICKS / 3) announce("Hai con khoá sừng/kìm, giằng co trên khúc gỗ...");
        if (t == BOUT_TICKS * 2 / 3) announce("Một con bắt đầu bị đẩy lùi!");
        if (t >= BOUT_TICKS) resolve();
    }

    private void resolve() {
        winner = Sumo.winner(fighters.get(0), fighters.get(1), rng);
        BeetleData win = fighters.get(winner), lose = fighters.get(1 - winner);
        win.wins++;
        lose.damage(5, "Kiệt sức sau trận đấu");
        announce("Sumo: " + win.species.vi + " " + Sumo.technique(win, rng) + ", " + lose.species.vi
                + " rơi khỏi khúc gỗ!");
        if (level instanceof ServerLevel server) ExperienceOrb.award(server, Vec3.atCenterOf(worldPosition), 3);
        sync(0);
    }

    private void announce(String message) {
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(8), x -> true)) {
            say(p, message);
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!stack.is(BeetleContent.BEETLE.get())) return false;
        BeetleData b = BeetleItem.read(stack);
        if (b == null || !b.isAlive() || b.stage != Stage.ADULT) say(player, "Chỉ bọ trưởng thành còn sống mới đấu.");
        else if (winner >= 0 || fighters.size() >= 2) say(player, "Lấy bọ cũ ra trước (chuột phải tay không).");
        else {
            fighters.add(b);
            consume(stack, player);
            if (fighters.size() == 2) {
                start = level.getGameTime();
                say(player, "Trận đấu bắt đầu!");
            } else {
                say(player, "Đặt thêm đối thủ.");
            }
            sync(fighting() ? 1 : 0);
        }
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (fighting()) { say(player, "Đang đấu, chờ một chút."); return; }
        removeContents().forEach(s -> give(player, s));
        sync(0);
    }

    @Override
    public void skip(double bioDays, boolean care) {
        if (fighting()) resolve();
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (BeetleData b : fighters) out.add(BeetleContent.beetleStack(b));
        fighters.clear();
        start = -1;
        winner = -1;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (BeetleData b : fighters) list.add(b.save());
        tag.put("Fighters", list);
        tag.putLong("Start", start);
        tag.putInt("Winner", winner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fighters.clear();
        ListTag list = tag.getList("Fighters", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) fighters.add(BeetleData.load(list.getCompound(i)));
        start = tag.contains("Start") ? tag.getLong("Start") : -1;
        winner = tag.contains("Winner") ? tag.getInt("Winner") : -1;
    }
}
