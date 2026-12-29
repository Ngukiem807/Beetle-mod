package com.example.beetle.item;

import com.example.beetle.core.Species;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Phần dùng chung cho spawn egg của hai loader: một item, loài ghi trong EntityTag. */
public final class BeetleSpawnEggs {
    private BeetleSpawnEggs() {}

    public static ItemStack withSpecies(ItemStack egg, Species species) {
        CompoundTag entity = new CompoundTag();
        entity.putString("SpawnSpecies", species.name());
        egg.addTagElement("EntityTag", entity);
        return egg;
    }

    public static Component name(ItemStack stack, Component fallback) {
        CompoundTag entity = stack.getTagElement("EntityTag");
        if (entity == null) return fallback;
        for (Species s : Species.values()) {
            if (s.name().equals(entity.getString("SpawnSpecies"))) {
                return Component.literal("Trứng triệu hồi: " + s.vi);
            }
        }
        return fallback;
    }
}
