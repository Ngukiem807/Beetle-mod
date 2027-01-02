import com.example.beetle.core.*;
import java.util.*;

/** Test phần lõi của Giai đoạn 4 (chạy không cần Minecraft). */
public class Gd4Test {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("OK  " + name);
    }

    static BeetleData male(Species s, int horn) {
        BeetleData d = new BeetleData();
        d.species = s; d.sex = BeetleData.Sex.MALE; d.stage = Stage.ADULT; d.jellyDays = 7;
        d.genome = Genome.average().withHorn(horn);
        d.sizeMm = s.maleMaxMm * 0.8;
        return d;
    }

    public static void main(String[] args) {
        Random r = new Random(7);
        p2(r);
        p3();
    }

    static void p2(Random r) {
        BeetleData lo = male(Species.HERCULES, 2), hi = male(Species.HERCULES, 4);
        check(!SizeModel.longWeapon(lo) && SizeModel.longWeapon(hi), "gene sừng dài được nhận ra");
        check(SizeModel.weaponMm(hi) > SizeModel.weaponMm(lo) * 1.25, "sừng dài dài hơn rõ rệt");
        int wins = 0;
        for (int i = 0; i < 400; i++) if (Sumo.winner(hi, lo, r) == 0) wins++;
        check(wins > 260 && wins < 400, "sừng dài lợi thế khi vật nhưng không thắng chắc (" + wins + "/400)");
        check(Sumo.technique(male(Species.TITANUS, 2), r).contains("kìm"), "kẹp kìm dùng đòn kìm");
    }

    /** Phần 3: đột biến, sừng khổng lồ, quan sát bằng kính lúp, sổ tay vật phẩm. */
    static void p3() {
        Random r = new Random(99);
        int mutants = 0, total = 20000;
        for (int i = 0; i < total; i++) if (BeetleData.wild(Species.HERCULES, r).mutation != Mutation.NONE) mutants++;
        check(mutants > total / 150 && mutants < total / 70, "bọ đột biến khoảng 1/100 (" + mutants + "/" + total + ")");
        int both = 0, one = 0;
        for (int i = 0; i < 2000; i++) {
            if (Mutation.inherit(Mutation.IRON, Mutation.IRON, r) == Mutation.IRON) both++;
            if (Mutation.inherit(Mutation.ENERGY, Mutation.NONE, r) == Mutation.ENERGY) one++;
        }
        check(both > 1300 && one > 350 && one < 650, "di truyền đột biến: hai bên 70%, một bên 25%");
        check("Iron Hercules".equals(Mutation.IRON.displayName(Species.HERCULES)), "tên Iron Hercules");

        BeetleData b = BeetleData.wildAdult(Species.HERCULES, r);
        b.mutation = Mutation.ENERGY;
        BeetleData copy = BeetleData.load(b.save());
        check(copy.mutation == Mutation.ENERGY, "đột biến được lưu vào NBT");
        List<String> seen = Observe.lines(b);
        check(seen.stream().anyMatch(l -> l.contains("Energy Hercules")), "kính lúp thấy đột biến");
        check(seen.stream().noneMatch(l -> l.contains(" mm") || l.contains(" g ")), "kính lúp không lộ số cân đo");
        check(ItemGuide.ENTRIES.size() > 80 && ItemGuide.ENTRIES.containsKey("trap_core")
                && ItemGuide.ENTRIES.containsKey("ethanol_box"), "sổ tay có mục cho vật phẩm mới");
    }
}
