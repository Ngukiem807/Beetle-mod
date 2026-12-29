package com.example.beetle.core;

/** 5 giai đoạn (L1-L3 và tiền nhộng là pha con của ấu trùng). Chỉ được đi tới pha kế tiếp. */
public enum Stage {
    EGG, L1, L2, L3, PREPUPA, PUPA, DORMANT, ADULT;

    public Stage next() { return this == ADULT ? ADULT : values()[ordinal() + 1]; }
    public boolean isFeedingLarva() { return this == L1 || this == L2 || this == L3; }
}
