package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Giáp kitin (cứng, nhẹ; đủ bộ được Kháng sát thương) và giáp vảy bọ hoa
 * (mỗi món một hiệu ứng; đủ bộ tàng hình).
 */
public class BeetleArmorItem extends ArmorItem {
    public enum Material implements ArmorMaterial {
        // Tên không có namespace: ảnh nằm ở assets/minecraft/textures/models/armor/ để chạy cả hai loader
        CHITIN("beetlebreeding_chitin", 20, new int[]{2, 5, 6, 2}, 1.0f, 12),
        SCALE("beetlebreeding_scale", 14, new int[]{2, 4, 5, 2}, 0f, 22);

        private final String name;
        private final int factor, enchant;
        private final int[] defense; // mũ, áo, quần, giày
        private final float toughness;

        Material(String name, int factor, int[] defense, float toughness, int enchant) {
            this.name = name;
            this.factor = factor;
            this.defense = defense;
            this.toughness = toughness;
            this.enchant = enchant;
        }

        private static int index(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 0;
                case CHESTPLATE -> 1;
                case LEGGINGS -> 2;
                case BOOTS -> 3;
            };
        }

        @Override public int getDurabilityForType(ArmorItem.Type type) {
            return new int[]{11, 16, 15, 13}[index(type)] * factor;
        }
        @Override public int getDefenseForType(ArmorItem.Type type) { return defense[index(type)]; }
        @Override public int getEnchantmentValue() { return enchant; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_TURTLE; }
        @Override public Ingredient getRepairIngredient() {
            return Ingredient.of(this == CHITIN ? BeetleContent.CHITIN.get() : BeetleContent.FLOWER_SCALE.get());
        }
        @Override public String getName() { return name; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return 0; }
    }

    private final Material material;
    private final EquipmentSlot slot;

    public BeetleArmorItem(Material material, ArmorItem.Type type, Properties props) {
        super(material, type, props);
        this.material = material;
        this.slot = switch (type) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    private static boolean fullSet(Player player, Material material) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(player.getItemBySlot(s).getItem() instanceof BeetleArmorItem armor) || armor.material != material) {
                return false;
            }
        }
        return true;
    }

    private static void give(Player player, MobEffect effect) {
        player.addEffect(new MobEffectInstance(effect, 300, 0, true, false));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int index, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 20 != 0 || !(entity instanceof Player player)
                || player.getItemBySlot(slot) != stack) return;
        if (material == Material.CHITIN) {
            if (slot == EquipmentSlot.CHEST && fullSet(player, material)) give(player, MobEffects.DAMAGE_RESISTANCE);
            return;
        }
        switch (slot) {
            case HEAD -> give(player, MobEffects.NIGHT_VISION);
            case CHEST -> {
                if (player.isShiftKeyDown() || fullSet(player, material)) give(player, MobEffects.INVISIBILITY);
            }
            case LEGS -> give(player, MobEffects.MOVEMENT_SPEED);
            case FEET -> {
                give(player, MobEffects.JUMP);
                give(player, MobEffects.SLOW_FALLING);
            }
            default -> { }
        }
    }
}
