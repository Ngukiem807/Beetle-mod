package com.example.beetle.core;

import java.util.Random;

/** Đấu sumo trên khúc gỗ: húc và nhấc đối thủ khỏi gỗ, không con nào chết. */
public final class Sumo {
    private Sumo() {}

    /** Sức đấu: cỡ, sừng/kìm, thể trạng; dị tật làm yếu. */
    public static double strength(BeetleData b) {
        double size = b.sizeMm > 0 ? b.sizeMm : 30;
        double weapon = b.sex == BeetleData.Sex.MALE && b.species.hasWeapon()
                ? 0.8 + 0.4 * b.genome.hornScore() : 0.5;
        double fit = Math.max(0.2, b.health / 100) * (1 + Math.min(7, b.jellyDays) / 25);
        return size * weapon * reach(b) * fit * (b.deformed ? 0.8 : 1)
                * (b.mutation == Mutation.IRON ? 1.25 : 1);
    }

    /** Gene sừng/kìm dài cho lợi thế tầm với. */
    public static double reach(BeetleData b) { return SizeModel.longWeapon(b) ? 1.12 : 1; }

    /** Miếng đánh quyết định, để thông báo. */
    public static String technique(BeetleData winner, Random r) {
        String[] moves = !winner.species.hasWeapon() || winner.sex != BeetleData.Sex.MALE
                ? new String[]{"húc đẩy", "luồn đầu lật ngửa"}
                : winner.species.family == Species.Family.LUCANIDAE
                ? new String[]{"kẹp nhấc bằng kìm", "quật ngửa bằng kìm", "khoá kìm đẩy lui"}
                : new String[]{"hất tung bằng sừng", "nâng bổng bằng sừng", "húc đẩy"};
        return moves[r.nextInt(moves.length)];
    }

    /** @return 0 nếu a thắng, 1 nếu b thắng */
    public static int winner(BeetleData a, BeetleData b, Random r) {
        double sa = strength(a) * (0.75 + 0.5 * r.nextDouble());
        double sb = strength(b) * (0.75 + 0.5 * r.nextDouble());
        return sa >= sb ? 0 : 1;
    }
}
