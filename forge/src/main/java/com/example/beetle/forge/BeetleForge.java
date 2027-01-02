package com.example.beetle.forge;

import com.example.beetle.BeetleContent;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import com.example.beetle.world.BeetleSpawner;
import com.example.beetle.world.TreeAging;
import com.example.beetle.item.BeetleSpawnEggs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Mod(BeetleContent.ID)
public class BeetleForge implements BeetleContent.Registrar {
    private final DeferredRegister<Block> blocks =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BeetleContent.ID);
    private final DeferredRegister<Item> items =
            DeferredRegister.create(ForgeRegistries.ITEMS, BeetleContent.ID);
    private final DeferredRegister<BlockEntityType<?>> blockEntities =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BeetleContent.ID);
    private final DeferredRegister<EntityType<?>> entities =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BeetleContent.ID);
    private final DeferredRegister<MenuType<?>> menus =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, BeetleContent.ID);
    private final DeferredRegister<RecipeSerializer<?>> serializers =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, BeetleContent.ID);
    private final DeferredRegister<CreativeModeTab> tabs =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BeetleContent.ID);

    public BeetleForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BeetleContent.register(this, ForgeBreedingChamberBlockEntity::new);
        ForgeNetwork.register();
        blocks.register(bus);
        items.register(bus);
        blockEntities.register(bus);
        entities.register(bus);
        menus.register(bus);
        serializers.register(bus);
        tabs.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::spawnPlacements);
        MinecraftForge.EVENT_BUS.addListener(this::levelTick);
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
            String name, BiFunction<BlockPos, BlockState, T> factory, List<Supplier<Block>> list) {
        return blockEntities.register(name, () -> BlockEntityType.Builder.<T>of(factory::apply,
                list.stream().map(Supplier::get).toArray(Block[]::new)).build(null));
    }

    @Override
    public <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String name, Supplier<MenuType<T>> factory) {
        return menus.register(name, factory);
    }

    @Override
    public <T extends Recipe<?>> Supplier<RecipeSerializer<T>> recipeSerializer(
            String name, Supplier<RecipeSerializer<T>> factory) {
        return serializers.register(name, factory);
    }

    @Override
    public Supplier<EntityType<BeetleEntity>> entity(String name, Supplier<EntityType<BeetleEntity>> factory) {
        return entities.register(name, factory);
    }

    @Override
    public Supplier<EntityType<LarvaEntity>> larvaEntity(String name, Supplier<EntityType<LarvaEntity>> factory) {
        return entities.register(name, factory);
    }

    /** Cây già chết tự nhiên. */
    private void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        TreeAging.tick(level);
        BeetleSpawner.tick(level);
    }

    @Override
    public Supplier<Item> spawnEgg(String name, Supplier<EntityType<BeetleEntity>> type, int background, int spots) {
        return items.register(name, () -> new ForgeSpawnEggItem(type, background, spots, new Item.Properties()) {
            @Override
            public Component getName(ItemStack stack) {
                return BeetleSpawnEggs.name(stack, super.getName(stack));
            }
        });
    }

    @Override
    public void creativeTab(String name, Component title, Supplier<ItemStack> icon,
                            Consumer<CreativeModeTab.Output> filler) {
        tabs.register(name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((parameters, output) -> filler.accept(output))
                .build());
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(BeetleContent.BEETLE_ENTITY.get(), BeetleEntity.createAttributes().build());
        event.put(BeetleContent.LARVA_ENTITY.get(), LarvaEntity.createAttributes().build());
    }

    private void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(BeetleContent.BEETLE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BeetleEntity::checkSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BeetleContent.LARVA_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LarvaEntity::checkSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
