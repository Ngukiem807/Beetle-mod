package com.example.beetle.fabric;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BreedingChamberBlockEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.function.BiFunction;
import java.util.function.Supplier;

public class BeetleFabric implements ModInitializer, BeetleContent.Registrar {
    private static ResourceLocation id(String path) {
        return new ResourceLocation(BeetleContent.ID, path);
    }

    @Override
    public void onInitialize() {
        BeetleContent.register(this, BreedingChamberBlockEntity::new);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> BeetleContent.creativeStacks().forEach(entries::accept));

        BiomeModifications.addFeature(
                BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, id("white_rotten_wood")));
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
            String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block) {
        BlockEntityType<T> type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name),
                FabricBlockEntityTypeBuilder.<T>create(factory::apply, block.get()).build());
        return () -> type;
    }
}
