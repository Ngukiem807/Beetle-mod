package com.example.beetle;

import com.example.beetle.block.*;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Species;
import com.example.beetle.item.BeetleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/** Danh sách nội dung dùng chung. Mỗi loader chỉ cần cài đặt Registrar. */
public final class BeetleContent {
    private BeetleContent() {}

    public static final String ID = "beetlebreeding";
    public static final String NBT_KEY = "Beetle"; // 1.20.1 dùng NBT, chưa có Data Components

    public interface Registrar {
        Supplier<Block> block(String name, Supplier<Block> factory);
        Supplier<Item> item(String name, Supplier<Item> factory);
        <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
                String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block);
    }

    public static Supplier<Block> REARING_BOX, MATING_BOX, EGG_BOX, BARREL, BREEDING_CHAMBER, ROTTEN_WOOD;
    public static Supplier<BlockEntityType<RearingBoxBlockEntity>> REARING_BOX_BE;
    public static Supplier<BlockEntityType<MatingBoxBlockEntity>> MATING_BOX_BE;
    public static Supplier<BlockEntityType<EggBoxBlockEntity>> EGG_BOX_BE;
    public static Supplier<BlockEntityType<FermentationBarrelBlockEntity>> BARREL_BE;
    public static Supplier<BlockEntityType<BreedingChamberBlockEntity>> CHAMBER_BE;

    public static Supplier<Item> BEETLE, DIGITAL_SCALE, DIGITAL_CALIPER, WATER_SPRAYER, BEETLE_JELLY,
            PROTEIN_JELLY, FLAKE_SOIL, FRESH_FLAKE_SOIL, KINSHI_BOTTLE, ARTIFICIAL_CELL, MANDIBLE_TIE,
            SOIL_SCOOP, SAWDUST, BRAN, YEAST, SOAKED_WOOD, DEBUG_CLOCK;

    private static final List<Supplier<Item>> TAB = new ArrayList<>();

    public static void register(Registrar r,
                                BiFunction<BlockPos, BlockState, BreedingChamberBlockEntity> chamberFactory) {
        REARING_BOX = box(r, "rearing_box", RearingBoxBlockEntity::new);
        MATING_BOX = box(r, "mating_box", MatingBoxBlockEntity::new);
        EGG_BOX = box(r, "egg_box", EggBoxBlockEntity::new);
        BARREL = box(r, "fermentation_barrel", FermentationBarrelBlockEntity::new);
        BREEDING_CHAMBER = box(r, "breeding_chamber", chamberFactory);
        ROTTEN_WOOD = r.block("white_rotten_wood",
                () -> new RottenWoodBlock(BlockBehaviour.Properties.of().strength(1.5f)));

        REARING_BOX_BE = r.blockEntity("rearing_box", RearingBoxBlockEntity::new, REARING_BOX);
        MATING_BOX_BE = r.blockEntity("mating_box", MatingBoxBlockEntity::new, MATING_BOX);
        EGG_BOX_BE = r.blockEntity("egg_box", EggBoxBlockEntity::new, EGG_BOX);
        BARREL_BE = r.blockEntity("fermentation_barrel", FermentationBarrelBlockEntity::new, BARREL);
        CHAMBER_BE = r.blockEntity("breeding_chamber", chamberFactory, BREEDING_CHAMBER);

        blockItem(r, "rearing_box", REARING_BOX);
        blockItem(r, "mating_box", MATING_BOX);
        blockItem(r, "egg_box", EGG_BOX);
        blockItem(r, "fermentation_barrel", BARREL);
        blockItem(r, "breeding_chamber", BREEDING_CHAMBER);
        blockItem(r, "white_rotten_wood", ROTTEN_WOOD);

        BEETLE = r.item("beetle", () -> new BeetleItem(new Item.Properties().stacksTo(1)));
        DIGITAL_SCALE = tool(r, "digital_scale");
        DIGITAL_CALIPER = tool(r, "digital_caliper");
        WATER_SPRAYER = tool(r, "water_sprayer");
        MANDIBLE_TIE = tool(r, "mandible_tie");
        SOIL_SCOOP = tool(r, "soil_scoop");
        BEETLE_JELLY = stack(r, "beetle_jelly");
        PROTEIN_JELLY = stack(r, "protein_jelly");
        FLAKE_SOIL = stack(r, "flake_soil");
        FRESH_FLAKE_SOIL = stack(r, "fresh_flake_soil");
        KINSHI_BOTTLE = stack(r, "kinshi_bottle");
        ARTIFICIAL_CELL = stack(r, "artificial_pupal_cell");
        SAWDUST = stack(r, "sawdust");
        BRAN = stack(r, "bran");
        YEAST = stack(r, "yeast");
        SOAKED_WOOD = stack(r, "soaked_rotten_wood");
        DEBUG_CLOCK = tool(r, "debug_clock");
    }

    private static Supplier<Block> box(Registrar r, String name,
                                       BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        return r.block(name, () -> new BeetleBlock(
                BlockBehaviour.Properties.of().strength(1.0f).noOcclusion(), factory));
    }

    private static void blockItem(Registrar r, String name, Supplier<Block> block) {
        TAB.add(r.item(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }

    private static Supplier<Item> tool(Registrar r, String name) {
        Supplier<Item> s = r.item(name, () -> new Item(new Item.Properties().stacksTo(1)));
        TAB.add(s);
        return s;
    }

    private static Supplier<Item> stack(Registrar r, String name) {
        Supplier<Item> s = r.item(name, () -> new Item(new Item.Properties()));
        TAB.add(s);
        return s;
    }

    public static ItemStack beetleStack(BeetleData data) {
        ItemStack s = new ItemStack(BEETLE.get());
        s.addTagElement(NBT_KEY, data.save());
        s.getOrCreateTag().putInt("CustomModelData", data.modelId());
        return s;
    }

    public static List<ItemStack> creativeStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (Supplier<Item> item : TAB) out.add(new ItemStack(item.get()));
        Random r = new Random();
        for (Species s : Species.values()) {
            out.add(beetleStack(BeetleData.wild(s, r)));                // trứng
            for (BeetleData.Sex sex : BeetleData.Sex.values()) {        // cặp trưởng thành để thử
                BeetleData adult = BeetleData.wildAdult(s, r);
                adult.sex = sex;
                adult.jellyDays = 7;
                out.add(beetleStack(adult));
            }
        }
        return out;
    }
}
