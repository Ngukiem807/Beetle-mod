package com.example.beetle.block;

/** Nhận hơi ẩm từ máy cấp ẩm tự động. */
public interface Humidifiable {
    /** @return số % ẩm đã cấp */
    double humidify(double target);
}
