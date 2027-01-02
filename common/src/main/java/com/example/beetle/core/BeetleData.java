package com.example.beetle.core;

import net.minecraft.nbt.CompoundTag;
import java.util.Random;
import java.util.UUID;

/** Dữ liệu của MỘT cá thể. Lưu trong NBT của item và của block entity. */
public final class BeetleData {
    public enum Sex { MALE, FEMALE }

    // Định danh và di truyền
    public UUID id = UUID.randomUUID();
    public UUID motherId, fatherId;          // null nếu là F0
    public Species species = Species.HERCULES;
    public Sex sex = Sex.MALE;
    public Bloodline bloodline = Bloodline.COMMON;
    public Genome genome = Genome.average();
    public int generation;                   // F0, F1, F2...
    public int inbreedingDepth;              // số đời cận huyết liên tiếp
    public boolean crossBred;

    // Phát triển
    public Stage stage = Stage.EGG;
    public double stageDays;                 // ngày đã ở pha hiện tại
    public double adultDays;
    public double weight = 0.05;             // gram
    public double peakWeight = 0.05;
    public double sizeMm;                    // chỉ có sau khi vũ hoá
    public double l3TempSum, l3TempDays;     // nhiệt trung bình ở L3, ảnh hưởng size
    public double jellyDays;                 // số ngày đã ăn jelly
    public int jellyStock;                   // jelly còn trong hộp (ngày)

    // Sức khoẻ
    public double health = 100;
    public double eggRot;                    // 0..1
    public double diarrhea;                  // ngày còn tiêu chảy
    public double lifeLost;                  // ngày tuổi thọ bị mất
    public boolean deformed;
    public Deformity deformity = Deformity.NONE;
    public double stress;                    // tích luỹ ở L3..nhộng, quyết định dị tật khi vũ hoá
    public double shockDays;                 // số ngày còn sốc vi sinh
    public boolean gutSeeded;                // ấu trùng đã từng ở một hũ, ruột đã quen một loại mùn
    public boolean fertile = true;           // trứng có được thụ tinh không (ẩn)
    public boolean weak;                     // lỗi phát triển bẩm sinh, chết non (ẩn)
    public boolean reared;                   // được người nuôi: chết luôn để lại xác
    public boolean preserved;                // đã ngâm cồn, không phân huỷ
    public int wins;                         // số trận sumo thắng
    public boolean cellBroken;               // kén tự nhiên bị sập
    public boolean artificialCell;
    public boolean mandibleTied;
    public String deathCause = "";
    public Mutation mutation = Mutation.NONE;

    // Sinh sản (chỉ bọ cái đã giao phối)
    public BeetleData sire;                  // bản chụp dữ liệu con đực
    public int eggsLeft;
    public double layTimer;
    public int proteinFeeds;                 // số lần ăn jelly giàu đạm

    public boolean isAlive() { return deathCause.isEmpty(); }

    public void damage(double amount, String cause) {
        if (!isAlive()) return;
        health = Math.max(0, health - amount);
        if (health == 0) deathCause = cause;
    }

    public void kill(String cause) {
        if (isAlive()) { health = 0; deathCause = cause; }
    }

    /** Pha sinh lý, null nếu không phải L3. */
    public L3Phase l3Phase() {
        if (stage != Stage.L3) return null;
        double p = stageDays / species.l3Days;
        return p < L3Phase.MID_START ? L3Phase.EARLY : p < L3Phase.LATE_START ? L3Phase.MID : L3Phase.LATE;
    }

    /** Ấu trùng đang thực sự ăn mùn (mạt kỳ và sốc vi sinh thì không). */
    public boolean isEating() {
        return isAlive() && stage.isFeedingLarva() && shockDays <= 0 && l3Phase() != L3Phase.LATE;
    }

    public String stageLabel() {
        L3Phase phase = l3Phase();
        return phase == null ? stage.label : stage.label + " " + phase.label;
    }

    public void deform(Deformity d) {
        deformity = d;
        deformed = d != Deformity.NONE;
    }

    /**
     * Gọi khi ấu trùng được chuyển vào một hũ. Lần vào hũ đầu tiên (L1 mới tách hoặc ấu trùng F0)
     * và bình nấm Kinshi không bị sốc.
     * @param acclimated mùn mới đã được trộn mùn cũ còn tốt
     * @return true nếu bị sốc vi sinh
     */
    public boolean moveToSubstrate(boolean acclimated, boolean kinshi, Random r) {
        if (!isAlive() || !stage.isFeedingLarva()) return false;
        boolean seeded = gutSeeded;
        gutSeeded = true;
        if (!seeded || kinshi || acclimated || l3Phase() == L3Phase.LATE) return false;
        shockDays = BioTime.BIO_DAYS_PER_MC_DAY * (1 + r.nextDouble()); // 1-2 ngày Minecraft
        return true;
    }

    public String generationLabel() {
        if (generation == 0) return "F0 (Wild)";
        return (crossBred ? "CBF" : "F") + generation;
    }

    public boolean readyToMate() {
        return isAlive() && stage == Stage.ADULT && jellyDays >= 7;
    }

    public static BeetleData wild(Species s, Random r) {
        BeetleData d = new BeetleData();
        d.species = s;
        d.sex = r.nextBoolean() ? Sex.MALE : Sex.FEMALE;
        d.genome = Genome.wild(r);
        if (r.nextDouble() < 0.01) d.genome.with(Genome.Color.MUTANT); // dòng màu đột biến bắt được ngoài tự nhiên
        d.bloodline = Bloodline.of(d.genome);
        d.mutation = Mutation.roll(r);
        return d;
    }

    /** Ấu trùng F0 đào được trong gỗ mục. */
    public static BeetleData wildLarva(Species s, Random r) {
        BeetleData d = wild(s, r);
        double max = d.sex == Sex.MALE ? s.maleMaxW : s.femaleMaxW;
        d.stage = r.nextBoolean() ? Stage.L2 : Stage.L3;
        d.weight = max * (d.stage == Stage.L2 ? 0.08 + 0.05 * r.nextDouble() : 0.25 + 0.2 * r.nextDouble());
        d.peakWeight = d.weight;
        d.stageDays = (d.stage == Stage.L2 ? s.l2Days : s.l3Days * L3Phase.MID_START) * r.nextDouble();
        return d;
    }

    /** Bọ trưởng thành F0: chưa ăn jelly nên chưa giao phối được ngay. */
    public static BeetleData wildAdult(Species s, Random r) {
        BeetleData d = wild(s, r);
        d.stage = Stage.ADULT;
        double max = d.sex == Sex.MALE ? s.maleMaxW : s.femaleMaxW;
        d.weight = d.peakWeight = max * (0.45 + 0.35 * r.nextDouble());
        d.sizeMm = BiologySimulator.computeSize(d, r);
        d.adultDays = r.nextInt(s.adultDays / 4);
        return d;
    }

    /** Số CustomModelData, phải khớp với overrides trong models/item/beetle.json. */
    public int modelId() {
        int v = species.ordinal() * 2 + (sex == Sex.MALE ? 0 : 1); // tối đa 10000 biến thể
        return switch (stage) {
            case EGG -> 1;
            case L1 -> 2;
            case L2 -> 3;
            case L3 -> 4;
            case PREPUPA -> 5;
            case PUPA -> 10000 + v;
            case TENERAL -> 30000 + v;
            case DORMANT, ADULT -> (mutantColor() ? 40000 : 20000) + v;
        };
    }

    /** Mang màu đột biến ánh kim (dùng texture riêng của loài). */
    public boolean mutantColor() { return genome.color() == Genome.Color.MUTANT; }

    private boolean relatedTo(BeetleData o) {
        if (id.equals(o.motherId) || id.equals(o.fatherId)) return true;
        if (o.id.equals(motherId) || o.id.equals(fatherId)) return true;
        return motherId != null && (motherId.equals(o.motherId) || motherId.equals(o.fatherId))
            || fatherId != null && (fatherId.equals(o.fatherId) || fatherId.equals(o.motherId));
    }

    /** Sinh một trứng từ cặp bố mẹ đã sẵn sàng. */
    public static BeetleData breed(BeetleData mother, BeetleData father, Random r) {
        if (mother.species != father.species || mother.sex != Sex.FEMALE || father.sex != Sex.MALE
                || !mother.readyToMate() || !father.readyToMate()) {
            throw new IllegalStateException("Cặp bố mẹ không hợp lệ hoặc chưa chín sinh dục");
        }
        BeetleData egg = new BeetleData();
        egg.species = mother.species;
        egg.sex = r.nextBoolean() ? Sex.MALE : Sex.FEMALE;
        egg.motherId = mother.id;
        egg.fatherId = father.id;
        egg.generation = Math.max(mother.generation, father.generation) + 1;
        boolean related = mother.relatedTo(father);
        egg.inbreedingDepth = related ? Math.max(mother.inbreedingDepth, father.inbreedingDepth) + 1 : 0;
        egg.crossBred = !related && (mother.bloodline != father.bloodline
                || mother.crossBred || father.crossBred);
        egg.genome = Genome.cross(mother.genome, father.genome, r);
        egg.reared = true;
        // một phần trứng không thụ tinh (mẹ già, cận huyết), một phần lỗi phát triển
        int steps = egg.inbreedingPenaltySteps();
        double fertility = 0.9 - 0.06 * steps - (mother.adultDays > mother.species.adultDays * 0.6 ? 0.2 : 0);
        egg.fertile = r.nextDouble() < fertility;
        egg.weak = r.nextDouble() < 0.05 + 0.03 * steps;
        egg.bloodline = Bloodline.of(egg.genome);
        egg.mutation = Mutation.inherit(mother.mutation, father.mutation, r);
        // Cận huyết từ F3: tăng tỷ lệ chết non
        if (r.nextDouble() < 0.10 * egg.inbreedingPenaltySteps()) egg.kill("Chết non do cận huyết");
        return egg;
    }

    public int inbreedingPenaltySteps() { return Math.max(0, inbreedingDepth - 2); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id);
        if (motherId != null) t.putUUID("Mother", motherId);
        if (fatherId != null) t.putUUID("Father", fatherId);
        t.putString("Species", species.name());
        t.putString("Sex", sex.name());
        t.putString("Bloodline", bloodline.name());
        t.putString("Genes", genome.encode());
        t.putString("Stage", stage.name());
        t.putInt("Generation", generation);
        t.putInt("Inbreeding", inbreedingDepth);
        t.putBoolean("CrossBred", crossBred);
        t.putDouble("StageDays", stageDays);
        t.putDouble("AdultDays", adultDays);
        t.putDouble("Weight", weight);
        t.putDouble("PeakWeight", peakWeight);
        t.putDouble("Size", sizeMm);
        t.putDouble("L3TempSum", l3TempSum);
        t.putDouble("L3TempDays", l3TempDays);
        t.putDouble("JellyDays", jellyDays);
        t.putInt("JellyStock", jellyStock);
        t.putDouble("Health", health);
        t.putDouble("EggRot", eggRot);
        t.putDouble("Diarrhea", diarrhea);
        t.putDouble("LifeLost", lifeLost);
        t.putBoolean("Deformed", deformed);
        t.putString("Deformity", deformity.name());
        t.putDouble("Stress", stress);
        t.putDouble("ShockDays", shockDays);
        t.putBoolean("GutSeeded", gutSeeded);
        t.putBoolean("Fertile", fertile);
        t.putBoolean("Weak", weak);
        t.putBoolean("Reared", reared);
        if (mutation != Mutation.NONE) t.putString("Mutation", mutation.name());
        t.putBoolean("Preserved", preserved);
        t.putInt("Wins", wins);
        t.putBoolean("CellBroken", cellBroken);
        t.putBoolean("ArtificialCell", artificialCell);
        t.putBoolean("MandibleTied", mandibleTied);
        t.putString("DeathCause", deathCause);
        t.putInt("EggsLeft", eggsLeft);
        t.putDouble("LayTimer", layTimer);
        t.putInt("Protein", proteinFeeds);
        if (sire != null) t.put("Sire", sire.save());
        return t;
    }

    /** Cá thể v2 chưa có gene: sinh cố định theo UUID, giữ đúng đặc điểm của dòng cũ. */
    private static Genome legacyGenome(UUID id, Bloodline line) {
        Genome g = Genome.wild(new Random(id.getLeastSignificantBits()));
        if (line == Bloodline.COLOR_MUTANT) g.with(Genome.Color.MUTANT);
        if (line == Bloodline.LONG_HORN) g.withHorn(3);
        if (line == Bloodline.HEAVY_BODY) g.withBuild(2);
        return g;
    }

    public static BeetleData load(CompoundTag t) {
        BeetleData d = new BeetleData();
        if (t.hasUUID("Id")) d.id = t.getUUID("Id");
        if (t.hasUUID("Mother")) d.motherId = t.getUUID("Mother");
        if (t.hasUUID("Father")) d.fatherId = t.getUUID("Father");
        d.species = Species.valueOf(t.getString("Species"));
        d.sex = Sex.valueOf(t.getString("Sex"));
        d.bloodline = Bloodline.valueOf(t.getString("Bloodline"));
        d.genome = t.contains("Genes") ? Genome.decode(t.getString("Genes")) : legacyGenome(d.id, d.bloodline);
        d.stage = Stage.valueOf(t.getString("Stage"));
        d.generation = t.getInt("Generation");
        d.inbreedingDepth = t.getInt("Inbreeding");
        d.crossBred = t.getBoolean("CrossBred");
        d.stageDays = t.getDouble("StageDays");
        d.adultDays = t.getDouble("AdultDays");
        d.weight = t.getDouble("Weight");
        d.peakWeight = t.getDouble("PeakWeight");
        d.sizeMm = t.getDouble("Size");
        d.l3TempSum = t.getDouble("L3TempSum");
        d.l3TempDays = t.getDouble("L3TempDays");
        d.jellyDays = t.getDouble("JellyDays");
        d.jellyStock = t.getInt("JellyStock");
        d.health = t.getDouble("Health");
        d.eggRot = t.getDouble("EggRot");
        d.diarrhea = t.getDouble("Diarrhea");
        d.lifeLost = t.getDouble("LifeLost");
        d.deformed = t.getBoolean("Deformed");
        if (t.contains("Deformity")) d.deformity = Deformity.valueOf(t.getString("Deformity"));
        else if (d.deformed) d.deformity = Deformity.legacy(d.species, d.sex == Sex.MALE);
        d.stress = t.getDouble("Stress");
        d.shockDays = t.getDouble("ShockDays");
        d.gutSeeded = t.getBoolean("GutSeeded");
        d.fertile = !t.contains("Fertile") || t.getBoolean("Fertile");
        d.weak = t.getBoolean("Weak");
        d.reared = t.getBoolean("Reared");
        d.mutation = Mutation.byName(t.getString("Mutation"));
        d.preserved = t.getBoolean("Preserved");
        d.wins = t.getInt("Wins");
        d.cellBroken = t.getBoolean("CellBroken");
        d.artificialCell = t.getBoolean("ArtificialCell");
        d.mandibleTied = t.getBoolean("MandibleTied");
        d.deathCause = t.getString("DeathCause");
        d.eggsLeft = t.getInt("EggsLeft");
        d.layTimer = t.getDouble("LayTimer");
        d.proteinFeeds = t.getInt("Protein");
        if (t.contains("Sire")) d.sire = load(t.getCompound("Sire"));
        return d;
    }
}
