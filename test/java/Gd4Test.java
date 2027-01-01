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
}
