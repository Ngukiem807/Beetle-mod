package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Mutation;
import com.example.beetle.core.SizeModel;
import com.example.beetle.core.Species;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Các bộ phận thu được từ một con bọ: dùng chung cho dao giải phẫu và khi bọ bị giết. */
public final class Dissection {
    private Dissection() {}

    /** Vảy bọ hoa và phần rơi thêm của dòng đột biến. */
    public static List<ItemStack> extras(BeetleData b, Random r) {
        List<ItemStack> out = new ArrayList<>();
        if (b.stage.isImago() && b.species.family == Species.Family.CETONIINAE) {
            out.add(new ItemStack(BeetleContent.FLOWER_SCALE.get(), 2 + r.nextInt(2)));
        }
        switch (b.mutation) {
            case IRON -> out.add(new ItemStack(Items.IRON_INGOT, 1 + r.nextInt(2)));
            case GOLDEN -> out.add(new ItemStack(Items.GOLD_NUGGET, 3 + r.nextInt(4)));
            case CRYSTAL -> out.add(new ItemStack(Items.AMETHYST_SHARD, 1 + r.nextInt(3)));
            case ENERGY -> out.add(new ItemStack(Items.REDSTONE, 2 + r.nextInt(3)));
            case EMBER -> out.add(new ItemStack(Items.GLOWSTONE_DUST, 1 + r.nextInt(2)));
            case FROST -> out.add(new ItemStack(Items.SNOWBALL, 2 + r.nextInt(3)));
            default -> { }
        }
        return out;
    }

    public static List<ItemStack> parts(BeetleData b, Random r) {
        List<ItemStack> out = new ArrayList<>();
        out.add(new ItemStack(BeetleContent.CHITIN.get(), b.stage.isImago() ? 2 : 1));
        if (b.stage.isImago() && b.sex == BeetleData.Sex.MALE && b.species.hasWeapon()) {
            boolean jaw = b.species.family == Species.Family.LUCANIDAE;
            boolean giant = SizeModel.giantWeapon(b);
            Item part = (jaw ? giant ? BeetleContent.GIANT_MANDIBLE : BeetleContent.MANDIBLE
                    : giant ? BeetleContent.GIANT_HORN : BeetleContent.HORN).get();
            out.add(new ItemStack(part, jaw ? 2 : 1));
        }
        out.addAll(extras(b, r));
        return out;
    }
}
