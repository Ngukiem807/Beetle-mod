package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Phần chung của mọi hộp chứa bọ. */
public abstract class BeetleContainerBlockEntity extends BeetleBlockEntity {
    private static final int INTERVAL = 100;
    private static final double MAX_CATCH_UP_DAYS = 30;

    protected final List<BeetleData> beetles = new ArrayList<>();
    protected final Random rng = new Random();
    protected double airTemp = 22;
    private double humidity = 65;
    private boolean locked; // có rêu hoặc gỗ ngâm giữ ẩm
    private long lastGameTime = -1;
    private List<ItemStack> displayCache;

    protected BeetleContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void simulate(double days);
    /** @return null nếu nhận, ngược lại là lý do từ chối */
    protected abstract String reject(BeetleData b);
    protected abstract String header();

    /** Nhận cá thể sau khi {@link #reject} đã cho phép. */
    protected void accept(BeetleData b, Player player) { beetles.add(b); }

    public double humidity() { return humidity; }
    protected void setHumidity(double value) { humidity = Math.max(0, Math.min(100, value)); }
    protected void lockHumidity() { locked = true; }

    @Override public boolean portable() { return true; }
    @Override protected boolean hasContent() { return !beetles.isEmpty(); }

    @Override
    public void onRoughBreak() {
        for (BeetleData b : beetles) {
            BiologySimulator.disturbTeneral(b, rng);
            BiologySimulator.disturbDormant(b, rng);
            if (!b.artificialCell) BiologySimulator.collapseCell(b, rng);
        }
    }

    // ---------- Dùng cho renderer ----------

    public List<BeetleData> beetles() { return beetles; }

    public List<ItemStack> displayStacks() {
        if (displayCache == null || displayCache.size() != beetles.size()) {
            displayCache = new ArrayList<>();
            for (BeetleData b : beetles) displayCache.add(BeetleContent.beetleStack(b));
        }
        return displayCache;
    }

    /** null = không có giá thể */
    public BlockState soilState() { return null; }
    public float soilHeight() { return 1 / 16f; }
    public boolean hasWood() { return false; }

    // ---------- Tick ----------

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % INTERVAL != 0) return;
        if (lastGameTime < 0) lastGameTime = now;
        double days = Math.min(MAX_CATCH_UP_DAYS, (now - lastGameTime) / (double) TICKS_PER_BIO_DAY);
        lastGameTime = now;
        airTemp = Climate.airTemp(level, worldPosition);
        advanceDays(days);
        sync(look());
    }

    public void advanceDays(double days) {
        while (days > 1e-9) {
            double step = Math.min(1, days);
            tickStep(step);
            days -= step;
        }
        displayCache = null;
    }

    protected void tickStep(double days) {
        double decay = airTemp > 26 ? 0.9 : 0.45;
        setHumidity(humidity - decay * (locked ? 0.1 : 1) * days);
        simulate(days);
    }

    @Override public void refresh() { sync(look()); }

    public int look() { return humidity() < 55 ? 0 : humidity() <= 75 ? 1 : 2; }
    public String moistureName() { return humidity() < 55 ? "khô" : humidity() <= 75 ? "ẩm" : "sũng nước"; }

    // ---------- Tương tác ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.DEBUG_CLOCK.get())) {
            if (!player.getAbilities().instabuild) {
                say(player, "Đồng hồ thử nghiệm chỉ dùng trong Creative.");
                return true;
            }
            airTemp = Climate.airTemp(level, worldPosition);
            advanceDays(10);
            say(player, "Đã tua 10 ngày sinh học.");
        } else if (water(stack, player)) {
            say(player, String.format(Locale.ROOT, "Độ ẩm: %.0f%% (%s)", humidity(), moistureName()));
        } else if (stack.is(BeetleContent.PEAT_MOSS.get()) || stack.is(BeetleContent.SOAKED_WOOD.get())) {
            lockHumidity();
            consume(stack, player);
            say(player, "Đã lót vật liệu giữ ẩm.");
        } else if (stack.is(BeetleContent.DIGITAL_SCALE.get()) || stack.is(BeetleContent.DIGITAL_CALIPER.get())
                || stack.is(BeetleContent.GENE_ANALYZER.get())) {
            say(player, "Không đo xuyên qua hộp: lấy ra, cầm bọ ở tay phụ rồi dùng dụng cụ.");
        } else if (stack.is(BeetleContent.BEETLE_JELLY.get())) {
            if (feed(player, false, false)) consume(stack, player);
        } else if (stack.is(BeetleContent.PROTEIN_JELLY.get())) {
            if (feed(player, false, true)) consume(stack, player);
        } else if (stack.is(Items.MELON_SLICE)) {
            if (feed(player, true, false)) consume(stack, player);
        } else if (stack.is(BeetleContent.BEETLE.get())) {
            insert(stack, player);
        } else {
            return false;
        }
        displayCache = null;
        sync(look());
        return true;
    }

    /** Phun sương +5, chai nước +20, xô nước +40; giấy thấm -10, mùn cưa khô -15. */
    private boolean water(ItemStack stack, Player player) {
        double amount;
        ItemStack returned = ItemStack.EMPTY;
        if (stack.is(BeetleContent.WATER_SPRAYER.get())) {
            amount = 5;
        } else if (stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER) {
            amount = 20;
            returned = new ItemStack(Items.GLASS_BOTTLE);
        } else if (stack.is(Items.WATER_BUCKET)) {
            amount = 40;
            returned = new ItemStack(Items.BUCKET);
        } else if (stack.is(Items.PAPER)) {
            amount = -10;
        } else if (stack.is(BeetleContent.SAWDUST.get())) {
            amount = -15;
        } else {
            return false;
        }
        setHumidity(humidity() + amount);
        if (!stack.is(BeetleContent.WATER_SPRAYER.get()) && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (!returned.isEmpty()) give(player, returned);
        }
        return true;
    }

    private boolean feed(Player player, boolean watery, boolean protein) {
        boolean fed = false;
        for (BeetleData b : beetles) {
            if (!b.isAlive()) continue;
            if (b.stage == Stage.DORMANT || b.stage == Stage.TENERAL) {
                BiologySimulator.disturbDormant(b, rng);
                BiologySimulator.disturbTeneral(b, rng);
                say(player, b.stage == Stage.DORMANT ? "Bọ đang ngủ đông bị stress!" : "Bọ non còn mềm, chưa ăn được.");
                fed = true;
            } else if (b.stage == Stage.ADULT) {
                b.jellyStock += 5;
                if (protein) b.proteinFeeds++;
                if (watery) b.diarrhea += 5;
                fed = true;
            }
        }
        say(player, fed ? "Đã cho ăn." : "Chưa có bọ trưởng thành để cho ăn.");
        return fed;
    }

    private void insert(ItemStack stack, Player player) {
        CompoundTag data = stack.getTagElement(BeetleContent.NBT_KEY);
        if (data == null) { say(player, "Item này chưa có dữ liệu bọ."); return; }
        BeetleData b = BeetleData.load(data);
        String reason = reject(b);
        if (reason != null) { say(player, reason); return; }
        accept(b, player);
        consume(stack, player);
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        showStatus(player);
    }

    /** Chỉ số cá thể sẽ lấy ra, -1 nếu không lấy được. */
    protected int extractIndex() { return beetles.size() - 1; }

    /** Lấy nhẹ tay bằng xẻng/vợt: không làm sập kén, nhưng nhộng mất kén tự nhiên. */
    protected void onExtract(BeetleData b) {
        BiologySimulator.disturbDormant(b, rng);
        BiologySimulator.disturbTeneral(b, rng);
        if (b.stage == Stage.PUPA || b.stage == Stage.PREPUPA) {
            b.cellBroken = true;
            b.artificialCell = false;
        }
        b.mandibleTied = false;
    }

    @Override
    public void takeOut(Player player, boolean withNet) {
        int i = extractIndex();
        if (i < 0) { say(player, beetles.isEmpty() ? "Hộp trống." : "Không có gì để lấy."); return; }
        if (withNet && !beetles.get(i).stage.isImago()) { say(player, "Ấu trùng và nhộng phải lấy bằng xẻng."); return; }
        BeetleData b = beetles.remove(i);
        onExtract(b);
        give(player, BeetleContent.beetleStack(b));
        displayCache = null;
        sync(look());
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> drops = new ArrayList<>();
        for (BeetleData b : beetles) {
            onExtract(b);
            drops.add(BeetleContent.beetleStack(b));
        }
        beetles.clear();
        displayCache = null;
        return drops;
    }

    // ---------- Hiển thị ----------

    public void showStatus(Player player) {
        say(player, header());
        int shown = 0, eggs = 0;
        for (BeetleData b : beetles) {
            if (b.stage == Stage.EGG && b.isAlive()) { eggs++; continue; }
            if (shown++ >= 6) continue;
            if (!b.isAlive()) { say(player, "✖ " + b.species.latin + ": " + b.deathCause); continue; }
            int bars = (int) (progress(b) * 10);
            String extra = b.cellBroken && !b.artificialCell ? " | KÉN SẬP!" : "";
            if (b.shockDays > 0) extra += " | SỐC VI SINH";
            if (b.deformed) extra += " | " + b.deformity.label;
            if (b.stage == Stage.ADULT) {
                extra += String.format(Locale.ROOT, " | jelly %.0f/7 ngày", Math.min(7, b.jellyDays));
                if (b.sire != null) extra += " | đã giao phối, còn " + b.eggsLeft + " trứng";
                if (b.mandibleTied) extra += " | đã buộc kìm";
            }
            say(player, String.format(Locale.ROOT, "%s %s [%s%s] %s | HP %.0f%s",
                    b.stageLabel(), b.sex == BeetleData.Sex.MALE ? "♂" : "♀",
                    "■".repeat(bars), "□".repeat(10 - bars), b.species.latin, b.health, extra));
        }
        if (eggs > 0) say(player, "Trứng: " + eggs);
    }

    public static double progress(BeetleData b) {
        Species s = b.species;
        double need = switch (b.stage) {
            case EGG -> s.eggDays; case L1 -> s.l1Days; case L2 -> s.l2Days; case L3 -> s.l3Days;
            case PREPUPA -> s.prepupaDays; case PUPA -> s.pupaDays; case TENERAL -> s.teneralDays;
            case DORMANT -> s.dormancyDays;
            case ADULT -> s.adultDays;
        };
        double done = b.stage == Stage.ADULT ? b.adultDays + b.lifeLost : b.stageDays;
        return Math.max(0, Math.min(1, done / need));
    }

    // ---------- Lưu ----------

    public static void saveBeetles(CompoundTag tag, List<BeetleData> from) {
        ListTag list = new ListTag();
        for (BeetleData b : from) list.add(b.save());
        tag.put("Beetles", list);
    }

    public static void loadBeetles(CompoundTag tag, List<BeetleData> into) {
        into.clear();
        ListTag list = tag.getList("Beetles", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) into.add(BeetleData.load(list.getCompound(i)));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveBeetles(tag, beetles);
        tag.putDouble("Humidity", humidity);
        tag.putBoolean("Locked", locked);
        tag.putDouble("AirTemp", airTemp);
        tag.putLong("LastTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadBeetles(tag, beetles);
        if (tag.contains("Humidity")) humidity = tag.getDouble("Humidity");
        locked = tag.getBoolean("Locked");
        if (tag.contains("AirTemp")) airTemp = tag.getDouble("AirTemp");
        lastGameTime = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
        displayCache = null;
    }
}
