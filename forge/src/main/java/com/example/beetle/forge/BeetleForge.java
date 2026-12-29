package com.example.beetle.forge;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.BiFunction;
import java.util.function.Supplier;

@Mod(BeetleContent.ID)
public class BeetleForge implements BeetleContent.Registrar {
    private final DeferredRegister<Block> blocks =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BeetleContent.ID);
    private final DeferredRegister<Item> items =
            DeferredRegister.create(ForgeRegistries.ITEMS, BeetleContent.ID);
    private final DeferredRegister<BlockEntityType<?>> blockEntities =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BeetleContent.ID);

    public BeetleForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BeetleContent.register(this, ForgeBreedingChamberBlockEntity::new);
        blocks.register(bus);
        items.register(bus);
        blockEntities.register(bus);
        bus.addListener(this::creativeTab);
    }

    @Override
    public Supplier<Block> block(String name, Supplier<Block> factory) {
        return blocks.register(name, factory);
    }

    @Override
    public Supplier<Item> item(String name, Supplier<Item> factory) {
        return items.register(name, factory);
    }

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
            String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<Block> block) {
        return blockEntities.register(name,
                () -> BlockEntityType.Builder.<T>of(factory::apply, block.get()).build(null));
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            BeetleContent.creativeStacks().forEach(event::accept);
        }
    }
}
