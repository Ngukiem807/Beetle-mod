package com.example.beetle.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Kết quả quan sát bằng kính lúp: tình trạng, không có số cân đo (phải dùng cân, thước, máy gen). */
public final class Observe {
    private Observe() {}

    /** Tiến độ giai đoạn hiện tại, 0..1. */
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

    public static List<String> lines(BeetleData b) {
        List<String> out = new ArrayList<>();
        out.add("#" + b.species.vi + " (" + b.species.latin + ")");
        if (b.mutation != Mutation.NONE) {
            out.add("+★ " + b.mutation.displayName(b.species) + ": " + b.mutation.effect);
        }
        if (!b.isAlive()) {
            out.add("!Đã chết: " + b.deathCause + (b.preserved ? " (đã ngâm cồn)" : ""));
            return out;
        }
        boolean sexed = b.stage.ordinal() >= Stage.PUPA.ordinal();
        out.add(b.stageLabel() + (sexed ? b.sex == BeetleData.Sex.MALE ? " ♂" : " ♀" : ""));
        out.add("%" + (int) (progress(b) * 100) + "|Tiến độ");
        out.add("%" + (int) b.health + "|Sức khoẻ");
        if (b.shockDays > 0) out.add("!Đang sốc vi sinh: bỏ ăn");
        if (b.cellBroken && !b.artificialCell) out.add("!Kén đã sập! Chuyển sang khay kén.");
        if (b.deformed) out.add("!Dị tật: " + b.deformity.label);
        if (b.stage == Stage.ADULT) {
            out.add(String.format(Locale.ROOT, "Đã ăn thạch %.0f/7 ngày", Math.min(7, b.jellyDays)));
            if (b.sire != null) out.add("+Đã giao phối, còn " + b.eggsLeft + " trứng");
            if (b.mandibleTied) out.add("Đang buộc kìm");
        }
        return out;
    }
}
