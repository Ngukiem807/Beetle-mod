package com.example.beetle.core;

/**
 * Môi trường tại một hộp nuôi.
 * @param airTemp       °C quanh hộp
 * @param substrateTemp °C trong mùn (mùn mới ủ có thể tới 50°C)
 * @param humidity      % ẩm của mùn
 * @param food          chất lượng thức ăn 0..1 (0 = hết)
 * @param kinshi        đang nuôi bằng bình nấm
 * @param jarMl         dung tích hũ (ml); 0 = không giới hạn (hộp kiểu cũ)
 */
public record Environment(double airTemp, double substrateTemp, double humidity, double food,
                          boolean kinshi, int jarMl) {
    public Environment(double airTemp, double substrateTemp, double humidity, double food, boolean kinshi) {
        this(airTemp, substrateTemp, humidity, food, kinshi, 0);
    }

    public double larvaTemp() { return Math.max(airTemp, substrateTemp); }
}
