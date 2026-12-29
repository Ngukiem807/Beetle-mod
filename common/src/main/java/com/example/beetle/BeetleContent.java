package com.example.beetle;

import com.example.beetle.block.*;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.L3Phase;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.item.BeetleItem;
import com.example.beetle.item.BeetleSpawnEggs;
import com.example.beetle.item.InsectNetItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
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
import java.util.function.Consumer;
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
        /** Đăng ký entity kèm thuộc tính và điều kiện sinh. */
        Supplier<EntityType<BeetleEntity>> entity(String name, Supplier<EntityType<BeetleEntity>> factory);
        Supplier<Item> spawnEgg(String name, Supplier<EntityType<BeetleEntity>> type, int background, int spots);
        void creativeTab(String name, Component title, Supplier<ItemStack> icon,
                         Consumer<CreativeModeTab.Output> filler);
    }

    public static Supplier<Block> REARING_BOX, MATING_BOX, EGG_BOX, BARREL, BREEDING_CHAMBER, ROTTEN_WOOD,
            FRUIT_TRAP, LIGHT_TRAP;
    public static Supplier<BlockEntityType<RearingBoxBlockEntity>> REARING_BOX_BE;
    public static Supplier<BlockEntityType<MatingBoxBlockEntity>> MATING_BOX_BE;
    public static Supplier<BlockEntityType<EggBoxBlockEntity>> EGG_BOX_BE;
    public static Supplier<BlockEntityType<FermentationBarrelBlockEntity>> BARREL_BE;
    public static Supplier<BlockEntityType<BreedingChamberBlockEntity>> CHAMBER_BE;
    public static Supplier<BlockEntityType<TrapBlockEntity>> FRUIT_TRAP_BE, LIGHT_TRAP_BE;
    public static Supplier<EntityType<BeetleEntity>> BEETLE_ENTITY;

    public static Supplier<Item> BEETLE, DIGITAL_SCALE, DIGITAL_CALIPER, WATER_SPRAYER, BEETLE_JELLY,
            PROTEIN_JELLY, FLAKE_SOIL, FRESH_FLAKE_SOIL, KINSHI_BOTTLE, ARTIFICIAL_CELL, MANDIBLE_TIE,
            SOIL_SCOOP, SAWDUST, BRAN, YEAST, SOAKED_WOOD, DEBUG_CLOCK, INSECT_NET, SPAWN_EGG;

    private static final List<Supplier<Item>> ITEM_TAB = new ArrayList<>();

    public static void register(Registrar r,
                                BiFunction<BlockPos, BlockState, BreedingChamberBlockEntity> chamberFactory) {
        REARING_BOX = box(r, "rearing_box", RearingBoxBlockEntity::new);
        MATING_BOX = box(r, "mating_box", MatingBoxBlockEntity::new);
        EGG_BOX = box(r, "egg_box", EggBoxBlockEntity::new);
        BARREL = box(r, "fermentation_barrel", FermentationBarrelBlockEntity::new);
        BREEDING_CHAMBER = box(r, "breeding_chamber", chamberFactory);
        ROTTEN_WOOD = r.block("white_rotten_wood",
                () -> new RottenWoodBlock(BlockBehaviour.Properties.of().strength(1.5f)));
        FRUIT_TRAP = r.block("fermented_fruit_trap", () -> new TrapBlock(
                BlockBehaviour.Properties.of().strength(1.0f).noOcclusion(), TrapBlockEntity::fruit));
        LIGHT_TRAP = r.block("light_trap", () -> new TrapBlock(
                BlockBehaviour.Properties.of().strength(1.5f).noOcclusion().lightLevel(state -> {
                    int look = state.getValue(BeetleBlock.LOOK);
                    return look == 1 || look == 2 ? 15 : 0;
                }), TrapBlockEntity::light));

        REARING_BOX_BE = r.blockEntity("rearing_box", RearingBoxBlockEntity::new, REARING_BOX);
        MATING_BOX_BE = r.blockEntity("mating_box", MatingBoxBlockEntity::new, MATING_BOX);
        EGG_BOX_BE = r.blockEntity("egg_box", EggBoxBlockEntity::new, EGG_BOX);
        BARREL_BE = r.blockEntity("fermentation_barrel", FermentationBarrelBlockEntity::new, BARREL);
        CHAMBER_BE = r.blockEntity("breeding_chamber", chamberFactory, BREEDING_CHAMBER);
        FRUIT_TRAP_BE = r.blockEntity("fermented_fruit_trap", TrapBlockEntity::fruit, FRUIT_TRAP);
        LIGHT_TRAP_BE = r.blockEntity("light_trap", TrapBlockEntity::light, LIGHT_TRAP);

        BEETLE_ENTITY = r.entity("beetle", () -> EntityType.Builder
                .<BeetleEntity>of(BeetleEntity::new, MobCategory.AMBIENT)
                .sized(0.5f, 0.3f)
                .clientTrackingRange(8)
                .build(ID + ":beetle"));

        blockItem(r, "rearing_box", REARING_BOX);
        blockItem(r, "mating_box", MATING_BOX);
        blockItem(r, "egg_box", EGG_BOX);
        blockItem(r, "fermentation_barrel", BARREL);
        blockItem(r, "breeding_chamber", BREEDING_CHAMBER);
        blockItem(r, "white_rotten_wood", ROTTEN_WOOD);
        blockItem(r, "fermented_fruit_trap", FRUIT_TRAP);
        blockItem(r, "light_trap", LIGHT_TRAP);

        BEETLE = r.item("beetle", () -> new BeetleItem(new Item.Properties().stacksTo(1)));
        SPAWN_EGG = r.spawnEgg("beetle_spawn_egg", BEETLE_ENTITY, 0x2b1a10, 0xc89a2c);
        INSECT_NET = r.item("insect_net", () -> new InsectNetItem(new Item.Properties().durability(128)));
        ITEM_TAB.add(INSECT_NET);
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

        // Hai trang riêng trong kho đồ Creative: vật phẩm và bọ
        r.creativeTab("items", Component.translatable("itemGroup.beetlebreeding.items"),
                () -> new ItemStack(INSECT_NET.get()), BeetleContent::fillItemTab);
        r.creativeTab("beetles", Component.translatable("itemGroup.beetlebreeding.beetles"),
                BeetleContent::tabIcon, BeetleContent::fillBeetleTab);
    }

    private static Supplier<Block> box(Registrar r, String name,
                                       BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        return r.block(name, () -> new BeetleBlock(
                BlockBehaviour.Properties.of().strength(1.0f).noOcclusion(), factory));
    }

    private static void blockItem(Registrar r, String name, Supplier<Block> block) {
        ITEM_TAB.add(r.item(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }

    private static Supplier<Item> tool(Registrar r, String name) {
        Supplier<Item> s = r.item(name, () -> new Item(new Item.Properties().stacksTo(1)));
        ITEM_TAB.add(s);
        return s;
    }

    private static Supplier<Item> stack(Registrar r, String name) {
        Supplier<Item> s = r.item(name, () -> new Item(new Item.Properties()));
        ITEM_TAB.add(s);
        return s;
    }

    public static ItemStack beetleStack(BeetleData data) {
        ItemStack s = new ItemStack(BEETLE.get());
        s.addTagElement(NBT_KEY, data.save());
        s.getOrCreateTag().putInt("CustomModelData", data.modelId());
        return s;
    }

    private static void fillItemTab(CreativeModeTab.Output out) {
        for (Supplier<Item> item : ITEM_TAB) out.accept(new ItemStack(item.get()));
    }

    private static ItemStack tabIcon() {
        BeetleData icon = BeetleData.wildAdult(Species.HERCULES, new Random(1));
        icon.sex = BeetleData.Sex.MALE;
        icon.bloodline = com.example.beetle.core.Bloodline.COMMON;
        return beetleStack(icon);
    }

    /** Mỗi loài: spawn egg, trứng, ấu trùng L3, đực, cái (đã sẵn sàng ghép đôi). */
    private static void fillBeetleTab(CreativeModeTab.Output out) {
        out.accept(new ItemStack(SPAWN_EGG.get()));
        Random r = new Random();
        for (Species s : Species.values()) {
            out.accept(BeetleSpawnEggs.withSpecies(new ItemStack(SPAWN_EGG.get()), s));
            out.accept(beetleStack(BeetleData.wild(s, r)));

            BeetleData larva = BeetleData.wild(s, r);
            larva.sex = BeetleData.Sex.MALE;
            larva.stage = Stage.L3;
            larva.stageDays = s.l3Days * L3Phase.MID_START;
            larva.weight = larva.peakWeight = s.maleMaxW * 0.6;
            out.accept(beetleStack(larva));

            for (BeetleData.Sex sex : BeetleData.Sex.values()) {
                BeetleData adult = BeetleData.wildAdult(s, r);
                adult.sex = sex;
                adult.weight = adult.peakWeight = (sex == BeetleData.Sex.MALE ? s.maleMaxW : s.femaleMaxW) * 0.7;
                adult.sizeMm = com.example.beetle.core.BiologySimulator.computeSize(adult, r);
                adult.jellyDays = 7;
                out.accept(beetleStack(adult));
            }
        }
    }
}
