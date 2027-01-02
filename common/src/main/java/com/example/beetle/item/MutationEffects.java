package com.example.beetle.item;

import com.example.beetle.core.Mutation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Hiệu ứng mà bọ đột biến truyền cho người đang cầm hoặc cõng nó. */
public final class MutationEffects {
    private MutationEffects() {}

    private static void give(Player player, MobEffect effect) {
        player.addEffect(new MobEffectInstance(effect, 300, 0, true, false));
    }

    public static void apply(Player player, Mutation mutation) {
        switch (mutation) {
            case IRON -> give(player, MobEffects.DAMAGE_RESISTANCE);
            case ENERGY -> {
                give(player, MobEffects.MOVEMENT_SPEED);
                give(player, MobEffects.JUMP);
            }
            case EMBER -> give(player, MobEffects.FIRE_RESISTANCE);
            case FROST -> give(player, MobEffects.SLOW_FALLING);
            case CRYSTAL -> give(player, MobEffects.NIGHT_VISION);
            case GOLDEN -> give(player, MobEffects.LUCK);
            case PHANTOM -> {
                if (player.isShiftKeyDown()) give(player, MobEffects.INVISIBILITY);
            }
            case NONE -> { }
        }
    }
}
