package com.example.beetle.core;

/** Quy đổi thời gian: 7 ngày Minecraft = 1 năm thật. Mọi số ngày trong Species là ngày THẬT. */
public final class BioTime {
    private BioTime() {}

    public static final int TICKS_PER_MC_DAY = 24000;
    public static final int MC_DAYS_PER_YEAR = 7;
    public static final int REAL_DAYS_PER_YEAR = 365;

    /** Khoảng 460,27 tick cho mỗi ngày thật. */
    public static final double TICKS_PER_BIO_DAY =
            (double) TICKS_PER_MC_DAY * MC_DAYS_PER_YEAR / REAL_DAYS_PER_YEAR;
    /** 1 ngày Minecraft là khoảng 52,14 ngày thật. */
    public static final double BIO_DAYS_PER_MC_DAY = (double) REAL_DAYS_PER_YEAR / MC_DAYS_PER_YEAR;

    public static double bioDays(long ticks) { return ticks / TICKS_PER_BIO_DAY; }
    public static double mcDays(double bioDays) { return bioDays / BIO_DAYS_PER_MC_DAY; }
}
