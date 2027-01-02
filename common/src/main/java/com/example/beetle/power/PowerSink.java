package com.example.beetle.power;

/** Khối nhận điện. */
public interface PowerSink {
    /** @return số điện đã nhận */
    int receivePower(int amount, boolean simulate);
    /** Pin: chỉ nhận phần dư từ máy phát. */
    default boolean isStorage() { return false; }
}
