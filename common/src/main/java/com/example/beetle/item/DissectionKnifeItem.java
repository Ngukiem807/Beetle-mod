package com.example.beetle.item;

import net.minecraft.world.item.SwordItem;

/** Dao giải phẫu: tách sừng, kìm, kitin, vảy từ xác bọ (kéo dao thả lên xác trong túi đồ). */
public class DissectionKnifeItem extends SwordItem {
    public DissectionKnifeItem(Properties props) { super(BeetleTiers.HORN, 0, -1.8f, props); }
}
