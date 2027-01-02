package com.example.beetle.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Đẩy điện từ một nguồn qua lưới dây tới các máy, chia đều; pin nhận phần dư. */
public final class PowerNetwork {
    private PowerNetwork() {}

    private static final int MAX_WIRES = 512;

    public static int push(Level level, BlockPos source, int amount, boolean fromStorage) {
        if (amount <= 0) return 0;
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        List<PowerSink> users = new ArrayList<>(), stores = new ArrayList<>();
        queue.add(source);
        seen.add(source);
        int wires = 0;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (!seen.add(next) || !level.isLoaded(next)) continue;
                if (level.getBlockState(next).getBlock() instanceof Wire) {
                    if (wires++ < MAX_WIRES) queue.add(next);
                } else if (level.getBlockEntity(next) instanceof PowerSink sink) {
                    (sink.isStorage() ? stores : users).add(sink);
                }
            }
        }
        int left = share(users, amount);
        if (!fromStorage) left = share(stores, left);
        return amount - left;
    }

    private static int share(List<PowerSink> sinks, int amount) {
        for (int i = 0; i < sinks.size() && amount > 0; i++) {
            amount -= sinks.get(i).receivePower(Math.max(1, amount / (sinks.size() - i)), false);
        }
        return amount;
    }
}
