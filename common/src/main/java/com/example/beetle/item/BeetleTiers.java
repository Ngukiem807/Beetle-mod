package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Chất liệu vũ khí làm từ sừng và kìm bọ. */
public enum BeetleTiers implements Tier {
    HORN(260, 6f, 2f, 14),
    GIANT(640, 7f, 4f, 18);

    private final int uses, enchant;
    private final float speed, bonus;

    BeetleTiers(int uses, float speed, float bonus, int enchant) {
        this.uses = uses;
        this.speed = speed;
        this.bonus = bonus;
        this.enchant = enchant;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return bonus; }
    @Override public int getLevel() { return 2; }
    @Override public int getEnchantmentValue() { return enchant; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(BeetleContent.CHITIN.get()); }
}
