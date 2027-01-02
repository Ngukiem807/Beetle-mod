package com.example.beetle.client;

import com.example.beetle.core.Mutation;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Deformity;
import com.example.beetle.core.Genome;
import com.example.beetle.core.SizeModel;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;

/** Ngoại hình suy từ gene, size và dị tật. */
public record BeetleLook(float weapon, Genome.Horn shape, Deformity deformity, float r, float g, float b,
                         Genome.Eye eye, boolean closedElytra, Mutation mutation) {
    public static final BeetleLook PLAIN =
            new BeetleLook(1, Genome.Horn.NORMAL, Deformity.NONE, 1, 1, 1, Genome.Eye.BLACK, false, Mutation.NONE);

    public static BeetleLook of(BeetleData d) {
        Genome g = d.genome;
        Genome.Color c = g.color();
        boolean armed = d.sex == BeetleData.Sex.MALE && d.species.hasWeapon();
        return new BeetleLook(armed ? SizeModel.weaponScale(d) : 1, armed ? g.hornShape() : Genome.Horn.NORMAL,
                d.deformity, c.r, c.g, c.b, g.eye(), d.species.family == Species.Family.CETONIINAE, d.mutation);
    }

    /** Texture dùng cho bọ đã vũ hoá. Đỏ và hổ phách nhuộm trên nền sáng (teneral) để thấy rõ. */
    public static String variant(BeetleData d) {
        if (d.stage == Stage.TENERAL) return "teneral";
        return switch (d.genome.color()) {
            case MUTANT -> "mutant";
            case RED, AMBER -> "teneral";
            default -> "adult";
        };
    }
}
