package com.example.beetle.fabric;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BreedingChamberBlockEntity;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import com.example.beetle.world.TreeAging;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.example.beetle.item.BeetleSpawnEggs;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BeetleFabric implements ModInitializer, BeetleContent.Registrar {
    private static ResourceLocation id(String path) {
        return new ResourceLocation(BeetleContent.ID, path);
    }

    @Override
    public void onInitialize() {
        BeetleContent.register(this, BreedingChamberBlockEntity::new);

        BiomeModifications.addFeature(
                BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, id("white_rotten_wood")));

        // Trùng trọng số với forge/biome_modifier/spawn_*.json
        ServerTickEvents.END_WORLD_TICK.register(TreeAging::tick); // cây già chết tự nhiên
        spawn("beetle_rich", 20);
        spawn("beetle_common", 12);
        spawn("beetle_sparse", 6);
        spawn("beetle_arid", 6);
    }

    private static void spawn(String tag, int weight) {
        TagKey<Biome> biomes = TagKey.create(Registries.BIOME, id(tag));
        BiomeModifications.addSpawn(BiomeSelectors.tag(biomes), MobCategory.AMBIENT,
                BeetleContent.BEETLE_ENTITY.get(), weight, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(biomes), MobCategory.AMBIENT,
                BeetleContent.LARVA_ENTITY.get(), Math.max(1, weight / 2), 1, 2);
    }

    @Override
    public Supplier<Block> block(String name, Supplier<Block> factory) {
        Block block = Registry.register(BuiltInRegistries.BLOCK, id(name), factory.get());
        return () -> block;
    }

    @Override
    public Supplier<Item> item(String name, Supplier<Item> factory) {
        Item item = Registry.register(BuiltInRegistries.ITEM, id(name), factory.get());
        return () -> item;
    }

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
            String name, BiFunction<BlockPos, BlockState, T> factory, List<Supplier<Block>> list) {
        BlockEntityType<T> type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name),
                FabricBlockEntityTypeBuilder.<T>create(factory::apply,
                        list.stream().map(Supplier::get).toArray(Block[]::new)).build());
        return () -> type;
    }

    @Override
    public <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String name, Supplier<MenuType<T>> factory) {
        MenuType<T> type = Registry.register(BuiltInRegistries.MENU, id(name), factory.get());
        return () -> type;
    }

    @Override
    public <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(
            String name, Supplier<RecipeSerializer<T>> factory) {
        RecipeSerializer<T> serializer = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id(name), factory.get());
        return () -> serializer;
    }

    @Override
    public Supplier<EntityType<BeetleEntity>> entity(String name, Supplier<EntityType<BeetleEntity>> factory) {
        EntityType<BeetleEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name), factory.get());
        FabricDefaultAttributeRegistry.register(type, BeetleEntity.createAttributes());
        SpawnPlacements.register(type, SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BeetleEntity::checkSpawn);
        return () -> type;
    }

    @Override
    public Supplier<EntityType<LarvaEntity>> larvaEntity(String name, Supplier<EntityType<LarvaEntity>> factory) {
        EntityType<LarvaEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name), factory.get());
        FabricDefaultAttributeRegistry.register(type, LarvaEntity.createAttributes());
        SpawnPlacements.register(type, SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LarvaEntity::checkSpawn);
        return () -> type;
    }

    @Override
    public Supplier<Item> spawnEgg(String name, Supplier<EntityType<BeetleEntity>> type, int background, int spots) {
        return item(name, () -> new SpawnEggItem(type.get(), background, spots, new Item.Properties()) {
            @Override
            public Component getName(ItemStack stack) {
                return BeetleSpawnEggs.name(stack, super.getName(stack));
            }
        });
    }

    @Override
    public void creativeTab(String name, Component title, Supplier<ItemStack> icon,
                            Consumer<CreativeModeTab.Output> filler) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(name), FabricItemGroup.builder()
                .title(title)
                .icon(icon)
                .displayItems((parameters, output) -> filler.accept(output))
                .build());
    }
}
