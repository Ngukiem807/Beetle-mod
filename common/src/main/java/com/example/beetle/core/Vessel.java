package com.example.beetle.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/**
 * Trạng thái một hũ nuôi, chai Kinshi hoặc khay kén. Dùng chung cho block đặt ngoài thế giới
 * và item nằm trong tủ mát, nên mọi chỉ số được giữ nguyên khi chuyển qua lại.
 */
public final class Vessel {
    public enum Substrate {
        EMPTY("trống"), FLAKE("mùn Flake"), SUPER_FLAKE("mùn Super Flake"), FRESH("mùn đang ủ"), KINSHI("nấm Kinshi"),
        CONIFER("mùn lá kim (độc)");

        public final String label;
        Substrate(String label) { this.label = label; }
    }

    public enum Kind { JAR, KINSHI, CELL }

    public static final int CARVED = 3; // khay kén: -1 trống, 0 mút nguyên, 1-2 đang khoét, 3 xong

    public final Kind kind;
    public final int volumeMl;
    public final List<BeetleData> beetles;
    public Substrate substrate = Substrate.EMPTY;
    public double food, humidity = 65, substrateTemp = 22;
    public boolean acclimated, holeCarved, mites, locked;
    public int carve = -1;
    public long lastTime = -1;   // lần cập nhật cuối, để hũ dạng item vẫn tính tiếp
    public double exposure = 1;  // độ hở khí, do nơi đang chứa đặt (không lưu)
    private UUID lastLarva; // ấu trùng vừa lấy ra: bỏ lại đúng hũ cũ thì không sốc

    public Vessel(Kind kind, int volumeMl) { this(kind, volumeMl, new ArrayList<>()); }

    public Vessel(Kind kind, int volumeMl, List<BeetleData> beetles) {
        this.kind = kind;
        this.volumeMl = volumeMl;
        this.beetles = beetles;
        if (kind == Kind.KINSHI) {
            substrate = Substrate.KINSHI;
            food = 1;
            humidity = 68;
        } else if (kind == Kind.CELL) {
            humidity = 0;
        }
    }

    public boolean kinshi() { return substrate == Substrate.KINSHI; }
    public boolean hasSubstrate() { return substrate != Substrate.EMPTY; }
    /** Mùn cũ còn đủ tốt để xúc đem cấy vi sinh. */
    public boolean canSeed() {
        return hasSubstrate() && !kinshi() && substrate != Substrate.FRESH && substrate != Substrate.CONIFER
                && food > 0.25 && !mites;
    }

    // ---------- Thao tác ----------

    /** Đổ mùn mới hoặc bổ sung. @return true nếu ấu trùng bên trong bị sốc vì mùn cũ đã hỏng */
    public boolean fill(Substrate s, double temp, Random rng) {
        boolean oldIsGood = canSeed();
        boolean shocked = false;
        substrate = s;
        food = 1;
        substrateTemp = s == Substrate.FRESH ? Fermentation.PEAK_TEMP : temp;
        humidity = 65;
        holeCarved = false;
        mites = false;
        acclimated = oldIsGood; // còn lại một phần mùn cũ tốt thì tự được cấy
        for (BeetleData b : beetles) shocked |= b.moveToSubstrate(acclimated, s == Substrate.KINSHI, rng);
        return shocked;
    }

    /** Máy trộn thay mùn kèm mùn mồi nên không sốc. */
    public void refillSeeded(Substrate s) {
        substrate = s;
        food = 1;
        mites = false;
        acclimated = true;
    }

    /** Trộn 20-30% mùn cũ còn tốt (bằng xẻng) vào hũ mới. */
    public boolean acclimate() {
        if (!hasSubstrate() || kinshi() || acclimated) return false;
        acclimated = true;
        return true;
    }

    /** @return null nếu nhận được, ngược lại là lý do từ chối */
    public String reject(BeetleData b) {
        if (!b.isAlive()) return "Cá thể đã chết.";
        if (!beetles.isEmpty()) return kind == Kind.CELL ? "Khay đã có nhộng." : "Mỗi hũ chỉ nuôi một con.";
        if (kind == Kind.CELL) {
            if (carve < CARVED) return "Cần đặt mút và khoét xong lòng kén đã.";
            return b.stage == Stage.PREPUPA || b.stage == Stage.PUPA || b.stage == Stage.TENERAL
                    ? null : "Khay kén chỉ nhận tiền nhộng, nhộng hoặc bọ non.";
        }
        if (!b.stage.isFeedingLarva() && b.stage != Stage.EGG) return "Hũ chỉ nhận trứng và ấu trùng.";
        if (!hasSubstrate()) return "Hũ chưa có mùn.";
        if (kinshi() && !holeCarved) return "Dùng xẻng khoét lỗ trên mặt nấm trước.";
        return null;
    }

    /** @return true nếu ấu trùng bị sốc vi sinh khi vào hũ */
    public boolean insert(BeetleData b, Random rng) {
        beetles.add(b);
        if (kind == Kind.CELL) {
            b.artificialCell = true;
            b.cellBroken = false;
            b.shockDays = 0;
            return false;
        }
        b.artificialCell = false;
        return b.moveToSubstrate(acclimated || b.id.equals(lastLarva), kinshi(), rng);
    }

    public void removed(BeetleData b) { lastLarva = b.id; }

    public void addWater(double amount) { humidity = Math.max(0, Math.min(100, humidity + amount)); }

    // ---------- Mô phỏng ----------

    /**
     * @param airHumidity độ ẩm không khí quanh hũ (%), NaN nếu không biết
     */
    public void tick(double airTemp, double airHumidity, double days, Random rng) {
        substrateTemp = airTemp + (substrateTemp - airTemp) * Math.exp(-0.15 * days);
        double rh = Double.isNaN(airHumidity) ? 65 : airHumidity;
        double decay = Humidity.loss(airTemp, rh, exposure * (kind == Kind.CELL ? 1.1 : 1));
        if (locked) decay *= 0.1;
        humidity = Math.max(0, humidity - decay * days);

        double quality = substrate == Substrate.SUPER_FLAKE ? 1.15 : 1;
        if (mites) quality *= 0.85;
        double available = kind == Kind.CELL ? 1 : hasSubstrate() ? food : 0;
        Environment env = new Environment(airTemp, substrateTemp, humidity, available, kinshi(),
                kind == Kind.CELL ? 0 : volumeMl, quality, substrate == Substrate.CONIFER);
        double eaten = 0;
        for (BeetleData b : beetles) {
            BiologySimulator.onBiologicalTick(b, env, days, rng);
            if (b.isEating()) {
                eaten += 0.4 + 0.8 * Math.min(1, b.weight / b.species.maleMaxW);
            }
        }
        BiologySimulator.cannibalism(beetles, days, rng);
        if (kind == Kind.CELL || !hasSubstrate()) return;

        food -= 0.012 * eaten * (800.0 / volumeMl) * (kinshi() ? 0.8 : 1) * days;
        if (kinshi() && airTemp > 25) food -= 0.02 * days; // tơ nấm chết, hoá đen
        if (mites) food -= 0.002 * days;
        else if (humidity > 78 && rng.nextDouble() < 0.004 * days) mites = true;
        food = Math.max(0, food);
    }

    // ---------- Lưu ----------

    /**
     * Chỉ lưu trạng thái hũ; danh sách bọ (khoá "Beetles") do tầng block/item lưu.
     * Giữ nguyên tên khoá của hộp nuôi v2 để đọc được thế giới cũ.
     */
    public void save(CompoundTag t) {
        t.putString("Substrate", substrate.name());
        t.putDouble("Food", food);
        t.putDouble("Humidity", humidity);
        t.putDouble("SubstrateTemp", substrateTemp);
        t.putBoolean("Acclimated", acclimated);
        t.putBoolean("Hole", holeCarved);
        t.putBoolean("Mites", mites);
        t.putBoolean("Locked", locked);
        t.putInt("Carve", carve);
        t.putLong("Time", lastTime);
        if (lastLarva != null) t.putUUID("LastLarva", lastLarva);
    }

    public void load(CompoundTag t) {
        if (t.contains("Substrate")) substrate = Substrate.valueOf(t.getString("Substrate"));
        else if (t.getBoolean("Kinshi")) substrate = Substrate.KINSHI;
        else if (t.getBoolean("Filled")) substrate = Substrate.FLAKE;
        if (t.contains("Food")) food = t.getDouble("Food");
        if (t.contains("Humidity")) humidity = t.getDouble("Humidity");
        if (t.contains("SubstrateTemp")) substrateTemp = t.getDouble("SubstrateTemp");
        acclimated = t.getBoolean("Acclimated");
        holeCarved = t.getBoolean("Hole") || t.contains("Kinshi") && !t.contains("Substrate");
        mites = t.getBoolean("Mites");
        locked = t.getBoolean("Locked");
        if (t.contains("Carve")) carve = t.getInt("Carve");
        lastTime = t.contains("Time") ? t.getLong("Time") : -1;
        lastLarva = t.hasUUID("LastLarva") ? t.getUUID("LastLarva") : null;
    }
}
