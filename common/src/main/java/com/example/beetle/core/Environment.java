package com.example.beetle.core;

/**
 * Môi trường tại một hộp nuôi.
 * @param airTemp       °C quanh hộp
 * @param substrateTemp °C trong mùn (mùn mới ủ có thể tới 50°C)
 * @param humidity      % ẩm của mùn
 * @param food          lượng thức ăn 0..1 (0 = hết)
 * @param kinshi        đang nuôi bằng nấm
 * @param jarMl         dung tích hũ (ml); 0 = không giới hạn
 * @param quality       độ giàu dinh dưỡng: 1 thường, 1.15 Super Flake, thấp hơn khi có mạt
 * @param toxic         giá thể làm từ gỗ lá kim
 */
public record Environment(double airTemp, double substrateTemp, double humidity, double food,
                          boolean kinshi, int jarMl, double quality, boolean toxic) {
    public Environment(double airTemp, double substrateTemp, double humidity, double food, boolean kinshi,
                       int jarMl, double quality) {
        this(airTemp, substrateTemp, humidity, food, kinshi, jarMl, quality, false);
    }

    public Environment(double airTemp, double substrateTemp, double humidity, double food, boolean kinshi) {
        this(airTemp, substrateTemp, humidity, food, kinshi, 0, 1);
    }

    public Environment(double airTemp, double substrateTemp, double humidity, double food, boolean kinshi,
                       int jarMl) {
        this(airTemp, substrateTemp, humidity, food, kinshi, jarMl, 1);
    }

    public double larvaTemp() { return Math.max(airTemp, substrateTemp); }
}
