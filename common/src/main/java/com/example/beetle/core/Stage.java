package com.example.beetle.core;

/** Các giai đoạn đời bọ (L1-L3 là ba tuổi ấu trùng). Chỉ được đi tới pha kế tiếp. */
public enum Stage {
    EGG("Trứng"), L1("Ấu trùng L1"), L2("Ấu trùng L2"), L3("Ấu trùng L3"),
    PREPUPA("Tiền nhộng"), PUPA("Nhộng"), TENERAL("Bọ non chờ cứng vỏ"),
    DORMANT("Ngủ đông"), ADULT("Trưởng thành");

    public final String label;

    Stage(String label) { this.label = label; }

    public Stage next() { return this == ADULT ? ADULT : values()[ordinal() + 1]; }
    public boolean isFeedingLarva() { return this == L1 || this == L2 || this == L3; }
    /** Đã mang hình bọ trưởng thành (vỏ còn mềm, ngủ đông hoặc hoạt động). */
    public boolean isImago() { return this == TENERAL || this == DORMANT || this == ADULT; }
}
