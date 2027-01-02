package com.example.beetle.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import com.example.beetle.core.Observe;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Humidity;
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
public abstract class BeetleContainerBlockEntity extends BeetleBlockEntity implements Humidifiable {
    private static final int INTERVAL = 100;
    private static final double MAX_CATCH_UP_DAYS = 30;

    protected final List<BeetleData> beetles = new ArrayList<>();
    protected final Random rng = new Random();
    protected double airTemp = 22, airRh = 65;
    private double smell; // số ngày có xác chưa ngâm nằm trong hộp
    private double humidity = 65;
    private boolean locked; // có rêu hoặc gỗ ngâm giữ ẩm
    protected long lastGameTime = -1;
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
    public double airTemp() { return airTemp; }
    public String headerText() { return header(); }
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
        airRh = Climate.airHumidity(level, worldPosition);
        if (waterlogged()) setHumidity(100);
        List<Stage> before = new ArrayList<>();
        for (BeetleData b : beetles) before.add(b.stage);
        advanceDays(days);
        sync(look());
        checkSmell(days);
        showTransitions(before);
    }

    /** Âm thanh và hạt khi có con nở, lột xác, hoá nhộng hay vũ hoá. */
    private void showTransitions(List<Stage> before) {
        if (!(level instanceof ServerLevel server)) return;
        for (int i = 0; i < Math.min(before.size(), beetles.size()); i++) {
            BeetleData b = beetles.get(i);
            if (b.stage == before.get(i) || !b.isAlive()) continue;
            server.sendParticles(b.stage == Stage.TENERAL ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.POOF,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5,
                    5, 0.2, 0.1, 0.2, 0.01);
            level.playSound(null, worldPosition,
                    b.stage == Stage.PUPA || b.stage == Stage.TENERAL ? SoundEvents.HONEY_BLOCK_PLACE
                            : SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.6f, 1.4f);
            return;
        }
    }

    private boolean waterlogged() {
        BlockState state = getBlockState();
        return state.hasProperty(BeetleBlock.WATERLOGGED) && state.getValue(BeetleBlock.WATERLOGGED);
    }

    /** Xác để lâu trong hộp bốc mùi. */
    private void checkSmell(double days) {
        boolean rotting = beetles.stream().anyMatch(b -> !b.isAlive() && !b.preserved && b.stage != Stage.EGG);
        smell = rotting ? smell + days : 0;
        if (smell > 52) CorpseBlockEntity.stink(level, worldPosition, 2);
    }

    @Override
    public void skip(double days, boolean care) {
        airTemp = Climate.airTemp(level, worldPosition);
        airRh = Climate.airHumidity(level, worldPosition);
        for (double left = days; left > 1e-9; left -= 1) {
            if (care) care();
            tickStep(Math.min(1, left));
        }
        displayCache = null;
        sync(look());
    }

    protected void care() {
        if (humidity() < 58) setHumidity(66);
    }

    @Override
    public double humidify(double target) {
        double before = humidity();
        if (before >= target - 1) return 0;
        setHumidity(Math.min(target, before + 4));
        setChanged();
        return humidity() - before;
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
        double decay = Humidity.loss(airTemp, airRh, 1.2); // hộp rộng thoáng hơn hũ
        setHumidity(humidity - decay * (locked ? 0.1 : 1) * days);
        simulate(days);
    }

    @Override public void refresh() { sync(look()); }

    public int look() { return humidity() < 55 ? 0 : humidity() <= 75 ? 1 : 2; }
    public String moistureName() { return humidity() < 55 ? "khô" : humidity() <= 75 ? "ẩm" : "sũng nước"; }

    // ---------- Tương tác ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (water(stack, player)) {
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
        b.reared = true;
        accept(b, player);
        consume(stack, player);
    }

    /** Tay không: client mở màn hình hộp, server không cần làm gì. */
    @Override
    public void useEmpty(Player player, boolean sneaking) {}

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



    public static double progress(BeetleData b) {
        return Observe.progress(b);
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
