package com.example.beetle;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.example.beetle.item.BeetleArmorItem;
import com.example.beetle.item.BeetleTiers;
import com.example.beetle.item.DissectionKnifeItem;
import com.example.beetle.item.MagnifierItem;
import com.example.beetle.block.*;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Bloodline;
import com.example.beetle.core.Genome;
import com.example.beetle.core.Vessel;
import com.example.beetle.core.L3Phase;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import com.example.beetle.item.DebugClockItem;
import com.example.beetle.item.FrassItem;
import com.example.beetle.item.MicroscopeItem;
import com.example.beetle.item.BeetleItem;
import com.example.beetle.item.BeetleSpawnEggs;
import com.example.beetle.item.CellCarverItem;
import com.example.beetle.item.SapBottleItem;
import net.minecraft.world.item.Items;
import com.example.beetle.item.EncyclopediaItem;
import com.example.beetle.item.FloralFoamItem;
import com.example.beetle.item.InsectNetItem;
import com.example.beetle.item.MeasureToolItem;
import com.example.beetle.item.SoilScoopItem;
import com.example.beetle.item.VesselItem;
import com.example.beetle.menu.IncubatorMenu;
import com.example.beetle.recipe.JarFillRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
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
                String name, BiFunction<BlockPos, BlockState, T> factory, List<Supplier<Block>> blocks);
        <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String name, Supplier<MenuType<T>> factory);
        <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(
                String name, Supplier<RecipeSerializer<T>> factory);
        /** Đăng ký entity kèm thuộc tính và điều kiện sinh. */
        Supplier<EntityType<BeetleEntity>> entity(String name, Supplier<EntityType<BeetleEntity>> factory);
        Supplier<EntityType<LarvaEntity>> larvaEntity(String name, Supplier<EntityType<LarvaEntity>> factory);
        Supplier<Item> spawnEgg(String name, Supplier<EntityType<BeetleEntity>> type, int background, int spots);
        void creativeTab(String name, Component title, Supplier<ItemStack> icon,
                         Consumer<CreativeModeTab.Output> filler);
    }

    public static Supplier<Block> JAR_500, REARING_BOX, JAR_1400, JAR_3200, JAR_5000, KINSHI_JAR, KINSHI_JAR_LARGE,
            CELL, MATING_BOX, EGG_BOX, LARGE_EGG_BOX, BARREL, MINI_CHAMBER, BREEDING_CHAMBER, LARGE_CHAMBER,
            ROTTEN_WOOD, FRUIT_TRAP, LIGHT_TRAP, RACK, HUMIDIFIER, MIXER, ARENA, SPECIMEN_FRAME, CORPSE,
            DEAD_LOG, DEAD_CONIFER_LOG, CONIFER_ROTTEN_WOOD, FLORAL_FOAM_BLOCK, DUG_SOIL, TREE_SAP,
            ETHANOL_BOX, CRUSHER, FUEL_GEN, SOLAR, BIO_GEN, BATTERY, CABLE, CONDUIT, TRAP_CORE, TRAP_FRAME, SUN_SHADE;
    public static Supplier<BlockEntityType<ConduitBlockEntity>> CONDUIT_BE;
    public static Supplier<BlockEntityType<GeneratorBlockEntity>> FUEL_GEN_BE, SOLAR_BE, BIO_GEN_BE;
    public static Supplier<BlockEntityType<BatteryBlockEntity>> BATTERY_BE;
    public static Supplier<BlockEntityType<CrusherBlockEntity>> CRUSHER_BE;
    public static Supplier<BlockEntityType<EthanolBoxBlockEntity>> ETHANOL_BOX_BE;
    public static Supplier<BlockEntityType<TrapCoreBlockEntity>> TRAP_CORE_BE;
    public static Supplier<Item> MAGNIFIER, FOAM_PIECE, KNIFE, HORN, GIANT_HORN, MANDIBLE, GIANT_MANDIBLE,
            FLOWER_SCALE, CHITIN_POWDER, RESIN;
    public static Supplier<BlockEntityType<RackBlockEntity>> RACK_BE;
    public static Supplier<BlockEntityType<AutoHumidifierBlockEntity>> HUMIDIFIER_BE;
    public static Supplier<BlockEntityType<AutoMixerBlockEntity>> MIXER_BE;
    public static Supplier<BlockEntityType<ArenaBlockEntity>> ARENA_BE;
    public static Supplier<BlockEntityType<SpecimenFrameBlockEntity>> FRAME_BE;
    public static Supplier<BlockEntityType<CorpseBlockEntity>> CORPSE_BE;
    public static Supplier<EntityType<LarvaEntity>> LARVA_ENTITY;
    public static Supplier<BlockEntityType<RearingBoxBlockEntity>> REARING_BOX_BE;
    public static Supplier<BlockEntityType<PupalCellBlockEntity>> CELL_BE;
    public static Supplier<BlockEntityType<MatingBoxBlockEntity>> MATING_BOX_BE;
    public static Supplier<BlockEntityType<EggBoxBlockEntity>> EGG_BOX_BE;
    public static Supplier<BlockEntityType<FermentationBarrelBlockEntity>> BARREL_BE;
    public static Supplier<BlockEntityType<BreedingChamberBlockEntity>> CHAMBER_BE;
    public static Supplier<BlockEntityType<TrapBlockEntity>> FRUIT_TRAP_BE, LIGHT_TRAP_BE;
    public static Supplier<EntityType<BeetleEntity>> BEETLE_ENTITY;
    public static Supplier<MenuType<IncubatorMenu>> MINI_MENU, STANDARD_MENU, LARGE_MENU;
    public static Supplier<RecipeSerializer<JarFillRecipe>> JAR_FILL;

    public static Supplier<Item> BEETLE, SPAWN_EGG, INSECT_NET, DIGITAL_SCALE, DIGITAL_CALIPER, GENE_ANALYZER,
            WATER_SPRAYER, MANDIBLE_TIE, SOIL_SCOOP, CELL_CARVER, FLORAL_FOAM, MITE_TREATMENT, PEAT_MOSS,
            ADDITIVE_POWDER, BEETLE_JELLY, PROTEIN_JELLY, FLAKE_SOIL, SUPER_FLAKE_SOIL, FRESH_FLAKE_SOIL,
            SAWDUST, BRAN, YEAST, SOAKED_WOOD, DEBUG_CLOCK, KINSHI_BOTTLE, ARTIFICIAL_CELL,
            BEETLE_LURE, ENCYCLOPEDIA, ETHANOL, CHITIN, FRASS, MICROSCOPE, CONIFER_SAWDUST, CONIFER_SOIL, SAP_BOTTLE;

    private static final List<Supplier<Item>> ITEM_TAB = new ArrayList<>();

    public static void register(Registrar r,
                                BiFunction<BlockPos, BlockState, BreedingChamberBlockEntity> chamberFactory) {
        // Hũ nuôi và chai nấm: {x0, z0, x1, z1, cao} của lòng hũ, đơn vị pixel
        JAR_500 = jar(r, "rearing_jar_500ml", Vessel.Kind.JAR, 500, new float[]{5, 5, 11, 11, 7});
        REARING_BOX = jar(r, "rearing_box", Vessel.Kind.JAR, 800, new float[]{4, 4, 12, 12, 10});
        JAR_1400 = jar(r, "rearing_box_1400ml", Vessel.Kind.JAR, 1400, new float[]{3, 3, 13, 13, 12});
        JAR_3200 = jar(r, "rearing_box_3200ml", Vessel.Kind.JAR, 3200, new float[]{1, 3, 15, 13, 11});
        JAR_5000 = jar(r, "rearing_jar_5000ml", Vessel.Kind.JAR, 5000, new float[]{1, 1, 15, 15, 14});
        KINSHI_JAR = jar(r, "kinshi_bottle", Vessel.Kind.KINSHI, 800, new float[]{5, 5, 11, 11, 11});
        KINSHI_JAR_LARGE = jar(r, "kinshi_bottle_1400ml", Vessel.Kind.KINSHI, 1400, new float[]{4, 4, 12, 12, 13});
        CELL = r.block("artificial_pupal_cell", () -> new PupalCellBlock(glassy()));
        MATING_BOX = box(r, "mating_box", MatingBoxBlockEntity::new);
        EGG_BOX = box(r, "egg_box", EggBoxBlockEntity::new);
        LARGE_EGG_BOX = box(r, "large_egg_box", EggBoxBlockEntity::new);
        BARREL = box(r, "fermentation_barrel", FermentationBarrelBlockEntity::new);
        MINI_CHAMBER = chamber(r, "mini_breeding_chamber", IncubatorBlock.Tier.MINI, chamberFactory);
        BREEDING_CHAMBER = chamber(r, "breeding_chamber", IncubatorBlock.Tier.STANDARD, chamberFactory);
        LARGE_CHAMBER = chamber(r, "large_breeding_chamber", IncubatorBlock.Tier.LARGE, chamberFactory);
        ROTTEN_WOOD = r.block("white_rotten_wood",
                () -> new RottenWoodBlock(BlockBehaviour.Properties.of().strength(1.5f).noOcclusion()));
        FRUIT_TRAP = r.block("fermented_fruit_trap", () -> new TrapBlock(glassy(), TrapBlockEntity::fruit));
        LIGHT_TRAP = r.block("light_trap", () -> new TrapBlock(glassy().lightLevel(state -> {
            int look = state.getValue(BeetleBlock.LOOK);
            return look == 1 || look == 2 ? 15 : 0;
        }), TrapBlockEntity::light));

        RACK = r.block("beetle_rack", () -> new RackBlock(glassy()));
        HUMIDIFIER = box(r, "auto_humidifier", AutoHumidifierBlockEntity::new);
        MIXER = machine(r, "auto_mixer", AutoMixerBlockEntity::new, Block.box(0, 0, 0, 16, 16, 16));
        ETHANOL_BOX = machine(r, "ethanol_box", EthanolBoxBlockEntity::new, Block.box(2, 0, 3, 14, 13, 13));
        CRUSHER = machine(r, "material_crusher", CrusherBlockEntity::new, Block.box(1, 0, 1, 15, 14, 15));
        FUEL_GEN = machine(r, "fuel_generator", GeneratorBlockEntity::fuel, Block.box(1, 0, 2, 15, 13, 14));
        SOLAR = machine(r, "solar_panel", GeneratorBlockEntity::solar, Block.box(0, 0, 0, 16, 6, 16));
        BIO_GEN = machine(r, "bio_generator", GeneratorBlockEntity::bio, Block.box(2, 0, 2, 14, 15, 14));
        BATTERY = machine(r, "battery", BatteryBlockEntity::new, Block.box(2, 0, 2, 14, 14, 14));
        TRAP_CORE = machine(r, "trap_core", TrapCoreBlockEntity::new, Block.box(1, 0, 1, 15, 10, 15));
        CABLE = r.block("power_cable",
                () -> new CableBlock(BlockBehaviour.Properties.of().strength(0.3f).noOcclusion()));
        CONDUIT = r.block("conduit_wall",
                () -> new ConduitBlock(BlockBehaviour.Properties.of().strength(1.5f).noOcclusion()));
        TRAP_FRAME = r.block("trap_frame",
                () -> new Block(BlockBehaviour.Properties.of().strength(1.0f).noOcclusion()));
        SUN_SHADE = r.block("sun_shade",
                () -> new SunShadeBlock(BlockBehaviour.Properties.of().strength(0.4f).noOcclusion()));
        ARENA = box(r, "beetle_arena", ArenaBlockEntity::new);
        SPECIMEN_FRAME = r.block("specimen_frame", () -> new SpecimenFrameBlock(glassy()));
        CORPSE = r.block("beetle_corpse", () -> new CorpseBlock(
                BlockBehaviour.Properties.of().strength(0.1f).noOcclusion().noCollission()));
        DEAD_LOG = r.block("dead_log", () -> new DeadLogBlock(
                BlockBehaviour.Properties.of().strength(1.5f).noOcclusion().randomTicks(), ROTTEN_WOOD));
        CONIFER_ROTTEN_WOOD = r.block("conifer_rotten_wood",
                () -> new Block(BlockBehaviour.Properties.of().strength(1.2f).noOcclusion()));
        DEAD_CONIFER_LOG = r.block("dead_conifer_log", () -> new DeadLogBlock(
                BlockBehaviour.Properties.of().strength(1.5f).noOcclusion().randomTicks(), CONIFER_ROTTEN_WOOD));
        FLORAL_FOAM_BLOCK = r.block("floral_foam_block",
                () -> new FloralFoamBlock(BlockBehaviour.Properties.of().strength(0.4f).noOcclusion().randomTicks()));

        DUG_SOIL = r.block("dug_soil",
                () -> new DugSoilBlock(BlockBehaviour.Properties.of().strength(0.5f).randomTicks()));
        TREE_SAP = r.block("tree_sap", () -> new TreeSapBlock(BlockBehaviour.Properties.of()
                .strength(0.2f).noOcclusion().noCollission().randomTicks()));

        RACK_BE = r.blockEntity("beetle_rack", RackBlockEntity::new, List.of(RACK));
        HUMIDIFIER_BE = r.blockEntity("auto_humidifier", AutoHumidifierBlockEntity::new, List.of(HUMIDIFIER));
        MIXER_BE = r.blockEntity("auto_mixer", AutoMixerBlockEntity::new, List.of(MIXER));
        ARENA_BE = r.blockEntity("beetle_arena", ArenaBlockEntity::new, List.of(ARENA));
        FRAME_BE = r.blockEntity("specimen_frame", SpecimenFrameBlockEntity::new, List.of(SPECIMEN_FRAME));
        CORPSE_BE = r.blockEntity("beetle_corpse", CorpseBlockEntity::new, List.of(CORPSE));
        REARING_BOX_BE = r.blockEntity("rearing_box", RearingBoxBlockEntity::new,
                List.of(REARING_BOX, JAR_500, JAR_1400, JAR_3200, JAR_5000, KINSHI_JAR, KINSHI_JAR_LARGE));
        CELL_BE = r.blockEntity("artificial_pupal_cell", PupalCellBlockEntity::new, List.of(CELL));
        MATING_BOX_BE = r.blockEntity("mating_box", MatingBoxBlockEntity::new, List.of(MATING_BOX));
        EGG_BOX_BE = r.blockEntity("egg_box", EggBoxBlockEntity::new, List.of(EGG_BOX, LARGE_EGG_BOX));
        BARREL_BE = r.blockEntity("fermentation_barrel", FermentationBarrelBlockEntity::new, List.of(BARREL));
        CHAMBER_BE = r.blockEntity("breeding_chamber", chamberFactory,
                List.of(BREEDING_CHAMBER, MINI_CHAMBER, LARGE_CHAMBER));
        FRUIT_TRAP_BE = r.blockEntity("fermented_fruit_trap", TrapBlockEntity::fruit, List.of(FRUIT_TRAP));
        LIGHT_TRAP_BE = r.blockEntity("light_trap", TrapBlockEntity::light, List.of(LIGHT_TRAP));

        CONDUIT_BE = r.blockEntity("conduit_wall", ConduitBlockEntity::new, List.of(CONDUIT));
        FUEL_GEN_BE = r.blockEntity("fuel_generator", GeneratorBlockEntity::fuel, List.of(FUEL_GEN));
        SOLAR_BE = r.blockEntity("solar_panel", GeneratorBlockEntity::solar, List.of(SOLAR));
        BIO_GEN_BE = r.blockEntity("bio_generator", GeneratorBlockEntity::bio, List.of(BIO_GEN));
        BATTERY_BE = r.blockEntity("battery", BatteryBlockEntity::new, List.of(BATTERY));
        CRUSHER_BE = r.blockEntity("material_crusher", CrusherBlockEntity::new, List.of(CRUSHER));
        ETHANOL_BOX_BE = r.blockEntity("ethanol_box", EthanolBoxBlockEntity::new, List.of(ETHANOL_BOX));
        TRAP_CORE_BE = r.blockEntity("trap_core", TrapCoreBlockEntity::new, List.of(TRAP_CORE));
        BEETLE_ENTITY = r.entity("beetle", () -> EntityType.Builder
                .<BeetleEntity>of(BeetleEntity::new, MobCategory.AMBIENT)
                .sized(0.5f, 0.3f)
                .clientTrackingRange(8)
                .build(ID + ":beetle"));
        LARVA_ENTITY = r.larvaEntity("larva", () -> EntityType.Builder
                .<LarvaEntity>of(LarvaEntity::new, MobCategory.AMBIENT)
                .sized(0.35f, 0.2f)
                .clientTrackingRange(8)
                .build(ID + ":larva"));
        MINI_MENU = r.menu("mini_incubator", () -> new MenuType<>(IncubatorMenu::mini, FeatureFlags.VANILLA_SET));
        STANDARD_MENU = r.menu("standard_incubator",
                () -> new MenuType<>(IncubatorMenu::standard, FeatureFlags.VANILLA_SET));
        LARGE_MENU = r.menu("large_incubator", () -> new MenuType<>(IncubatorMenu::large, FeatureFlags.VANILLA_SET));
        JAR_FILL = r.recipeSerializer("jar_fill", () -> new SimpleCraftingRecipeSerializer<>(JarFillRecipe::new));

        vessel(r, "rearing_jar_500ml", JAR_500);
        vessel(r, "rearing_box", REARING_BOX);
        vessel(r, "rearing_box_1400ml", JAR_1400);
        vessel(r, "rearing_box_3200ml", JAR_3200);
        vessel(r, "rearing_jar_5000ml", JAR_5000);
        KINSHI_BOTTLE = vessel(r, "kinshi_bottle", KINSHI_JAR);
        vessel(r, "kinshi_bottle_1400ml", KINSHI_JAR_LARGE);
        ARTIFICIAL_CELL = vessel(r, "artificial_pupal_cell", CELL);
        blockItem(r, "mating_box", MATING_BOX);
        blockItem(r, "egg_box", EGG_BOX);
        hidden(r, "large_egg_box", LARGE_EGG_BOX); // trùng công dụng: chỉ giữ cho thế giới cũ
        blockItem(r, "fermentation_barrel", BARREL);
        hidden(r, "mini_breeding_chamber", MINI_CHAMBER);
        blockItem(r, "breeding_chamber", BREEDING_CHAMBER);
        hidden(r, "large_breeding_chamber", LARGE_CHAMBER);
        blockItem(r, "beetle_rack", RACK);
        blockItem(r, "auto_humidifier", HUMIDIFIER);
        blockItem(r, "auto_mixer", MIXER);
        blockItem(r, "ethanol_box", ETHANOL_BOX);
        blockItem(r, "material_crusher", CRUSHER);
        blockItem(r, "fuel_generator", FUEL_GEN);
        blockItem(r, "solar_panel", SOLAR);
        blockItem(r, "bio_generator", BIO_GEN);
        blockItem(r, "battery", BATTERY);
        blockItem(r, "power_cable", CABLE);
        blockItem(r, "conduit_wall", CONDUIT);
        blockItem(r, "trap_core", TRAP_CORE);
        blockItem(r, "trap_frame", TRAP_FRAME);
        blockItem(r, "sun_shade", SUN_SHADE);
        blockItem(r, "beetle_arena", ARENA);
        blockItem(r, "specimen_frame", SPECIMEN_FRAME);
        blockItem(r, "dead_log", DEAD_LOG);
        blockItem(r, "dead_conifer_log", DEAD_CONIFER_LOG);
        blockItem(r, "conifer_rotten_wood", CONIFER_ROTTEN_WOOD);
        blockItem(r, "white_rotten_wood", ROTTEN_WOOD);
        blockItem(r, "fermented_fruit_trap", FRUIT_TRAP);
        blockItem(r, "light_trap", LIGHT_TRAP);

        BEETLE = r.item("beetle", () -> new BeetleItem(new Item.Properties().stacksTo(1)));
        SPAWN_EGG = r.spawnEgg("beetle_spawn_egg", BEETLE_ENTITY, 0x2b1a10, 0xc89a2c);
        INSECT_NET = listed(r, "insect_net", () -> new InsectNetItem(new Item.Properties().durability(128)));
        ENCYCLOPEDIA = listed(r, "beetle_encyclopedia",
                () -> new EncyclopediaItem(new Item.Properties().stacksTo(1)));
        BEETLE_LURE = stack(r, "beetle_lure");
        DIGITAL_SCALE = measure(r, "digital_scale", MeasureToolItem.Kind.SCALE);
        DIGITAL_CALIPER = measure(r, "digital_caliper", MeasureToolItem.Kind.CALIPER);
        GENE_ANALYZER = measure(r, "gene_analyzer", MeasureToolItem.Kind.GENES);
        SAP_BOTTLE = listed(r, "sap_bottle", () -> new SapBottleItem(
                new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(16)));
        SOIL_SCOOP = listed(r, "soil_scoop", () -> new SoilScoopItem(new Item.Properties().stacksTo(1)));
        CELL_CARVER = listed(r, "cell_carver", () -> new CellCarverItem(new Item.Properties().durability(64)));
        FLORAL_FOAM = listed(r, "floral_foam_block",
                () -> new FloralFoamItem(FLORAL_FOAM_BLOCK.get(), new Item.Properties().stacksTo(16)));
        MICROSCOPE = listed(r, "microscope", () -> new MicroscopeItem(new Item.Properties().stacksTo(1)));
        FRASS = listed(r, "frass", () -> new FrassItem(new Item.Properties()));
        CHITIN = stack(r, "chitin");
        ETHANOL = stack(r, "ethanol");
        CONIFER_SAWDUST = stack(r, "conifer_sawdust");
        CONIFER_SOIL = stack(r, "conifer_flake_soil");
        WATER_SPRAYER = tool(r, "water_sprayer");
        MANDIBLE_TIE = tool(r, "mandible_tie");
        MITE_TREATMENT = stack(r, "mite_treatment");
        PEAT_MOSS = stack(r, "peat_moss");
        ADDITIVE_POWDER = stack(r, "additive_powder");
        BEETLE_JELLY = stack(r, "beetle_jelly");
        PROTEIN_JELLY = stack(r, "protein_jelly");
        FLAKE_SOIL = stack(r, "flake_soil");
        SUPER_FLAKE_SOIL = stack(r, "super_flake_soil");
        FRESH_FLAKE_SOIL = stack(r, "fresh_flake_soil");
        SAWDUST = stack(r, "sawdust");
        BRAN = stack(r, "bran");
        YEAST = stack(r, "yeast");
        SOAKED_WOOD = stack(r, "soaked_rotten_wood");
        MAGNIFIER = listed(r, "magnifier", () -> new MagnifierItem(new Item.Properties().stacksTo(1)));
        KNIFE = listed(r, "dissection_knife", () -> new DissectionKnifeItem(new Item.Properties()));
        FOAM_PIECE = stack(r, "foam_piece");
        RESIN = stack(r, "resin");
        CHITIN_POWDER = stack(r, "chitin_powder");
        FLOWER_SCALE = stack(r, "flower_scale");
        HORN = stack(r, "beetle_horn");
        GIANT_HORN = stack(r, "giant_beetle_horn");
        MANDIBLE = stack(r, "beetle_mandible");
        GIANT_MANDIBLE = stack(r, "giant_beetle_mandible");
        weapon(r, "horn_lance", BeetleTiers.HORN, 4, -2.8f);
        weapon(r, "giant_horn_lance", BeetleTiers.GIANT, 5, -2.9f);
        weapon(r, "mandible_blade", BeetleTiers.HORN, 2, -1.9f);
        weapon(r, "giant_mandible_blade", BeetleTiers.GIANT, 2, -1.8f);
        for (BeetleArmorItem.Material material : BeetleArmorItem.Material.values()) {
            String prefix = material == BeetleArmorItem.Material.CHITIN ? "chitin_" : "scale_";
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                listed(r, prefix + type.name().toLowerCase(java.util.Locale.ROOT),
                        () -> new BeetleArmorItem(material, type, new Item.Properties()));
            }
        }
        DEBUG_CLOCK = listed(r, "debug_clock", () -> new DebugClockItem(new Item.Properties().stacksTo(1)));

        // Hai trang riêng trong kho đồ Creative: vật phẩm và bọ
        r.creativeTab("items", Component.translatable("itemGroup.beetlebreeding.items"),
                () -> new ItemStack(INSECT_NET.get()), BeetleContent::fillItemTab);
        r.creativeTab("beetles", Component.translatable("itemGroup.beetlebreeding.beetles"),
                BeetleContent::tabIcon, BeetleContent::fillBeetleTab);
    }

    private static Supplier<Block> machine(Registrar r, String name,
                                           BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory,
                                           VoxelShape shape) {
        return r.block(name, () -> new MachineBlock(
                BlockBehaviour.Properties.of().strength(1.5f).noOcclusion(), factory, shape));
    }

    private static void weapon(Registrar r, String name, BeetleTiers tier, int damage, float speed) {
        listed(r, name, () -> new SwordItem(tier, damage, speed, new Item.Properties()));
    }

    private static BlockBehaviour.Properties glassy() {
        return BlockBehaviour.Properties.of().strength(1.0f).noOcclusion();
    }

    private static Supplier<Block> jar(Registrar r, String name, Vessel.Kind kind, int ml, float[] inner) {
        return r.block(name, () -> new JarBlock(glassy(), kind, ml, inner));
    }

    private static Supplier<Block> chamber(Registrar r, String name, IncubatorBlock.Tier tier,
                                           BiFunction<BlockPos, BlockState, BreedingChamberBlockEntity> factory) {
        return r.block(name, () -> new IncubatorBlock(glassy(), tier, factory));
    }

    private static Supplier<Item> vessel(Registrar r, String name, Supplier<Block> block) {
        return listed(r, name, () -> new VesselItem(block.get(), new Item.Properties().stacksTo(16)));
    }

    private static Supplier<Item> measure(Registrar r, String name, MeasureToolItem.Kind kind) {
        return listed(r, name, () -> new MeasureToolItem(new Item.Properties().stacksTo(1), kind));
    }

    private static Supplier<Item> listed(Registrar r, String name, Supplier<Item> factory) {
        Supplier<Item> s = r.item(name, factory);
        ITEM_TAB.add(s);
        return s;
    }

    private static Supplier<Block> box(Registrar r, String name,
                                       BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        return r.block(name, () -> new BeetleBlock(
                BlockBehaviour.Properties.of().strength(1.0f).noOcclusion(), factory));
    }

    /** Đăng ký nhưng không hiện trong Creative và không có công thức. */
    private static void hidden(Registrar r, String name, Supplier<Block> block) {
        r.item(name, () -> new BlockItem(block.get(), new Item.Properties()));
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

    /** Các vật phẩm trong trang Creative, dùng cho mục Vật phẩm của sổ tay. */
    public static List<Supplier<Item>> itemTab() { return ITEM_TAB; }

    private static void fillItemTab(CreativeModeTab.Output out) {
        for (Supplier<Item> item : ITEM_TAB) out.accept(new ItemStack(item.get()));
    }

    private static ItemStack tabIcon() {
        BeetleData icon = BeetleData.wildAdult(Species.HERCULES, new Random(1));
        icon.sex = BeetleData.Sex.MALE;
        icon.genome = Genome.average().with(Genome.Color.NORMAL);
        icon.bloodline = Bloodline.COMMON;
        return beetleStack(icon);
    }

    /** Mỗi loài: spawn egg, trứng, ấu trùng L3, đực, cái (đã sẵn sàng ghép đôi). */
    private static void fillBeetleTab(CreativeModeTab.Output out) {
        out.accept(new ItemStack(SPAWN_EGG.get()));
        Random r = new Random();
        for (Species s : new Species[]{Species.HERCULES, Species.KABUTO, Species.GIRAFFA}) {
            for (Genome genome : showcase()) out.accept(beetleStack(showcaseBeetle(s, genome, r)));
        }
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

    /** Mẫu trưng bày các đột biến: mắt, màu, dáng sừng và gene size tối đa. */
    private static Genome[] showcase() {
        return new Genome[]{
                Genome.average().withSize(2).withBuild(2).withHorn(4),
                Genome.average().with(Genome.Eye.WHITE),
                Genome.average().with(Genome.Eye.RED).with(Genome.Color.RED),
                Genome.average().with(Genome.Color.BLACK).with(Genome.Horn.HOOKED),
                Genome.average().with(Genome.Color.AMBER).with(Genome.Eye.ORANGE).with(Genome.Horn.WIDE),
                Genome.average().with(Genome.Horn.SPLIT).withHorn(4)};
    }

    private static BeetleData showcaseBeetle(Species s, Genome genome, Random r) {
        BeetleData b = BeetleData.wildAdult(s, r);
        b.sex = BeetleData.Sex.MALE;
        b.genome = genome;
        b.bloodline = Bloodline.of(genome);
        b.weight = b.peakWeight = s.maleMaxW * (genome.sizeScore() > 0.9 ? 1.3 : 0.85);
        b.sizeMm = com.example.beetle.core.BiologySimulator.computeSize(b, r);
        b.jellyDays = 7;
        return b;
    }
}
