package com.example.beetle.menu;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BreedingChamberBlockEntity;
import com.example.beetle.block.IncubatorBlock.Tier;
import com.example.beetle.item.VesselItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Sơ đồ tầng kệ: các ô hũ, ô cấp ẩm, túi đồ. Nút 0/1 giảm/tăng nhiệt. */
public class IncubatorMenu extends AbstractContainerMenu {
    public final Tier tier;
    public final ContainerData data;
    private final Container container;

    public IncubatorMenu(int id, Inventory inventory, Container container, Tier tier, ContainerData data) {
        super(type(tier), id);
        this.tier = tier;
        this.data = data;
        this.container = container;
        for (int i = 0; i < tier.jarSlots; i++) {
            addSlot(new Slot(container, i, 8 + (i % tier.columns) * 18, 20 + (i / tier.columns) * 22) {
                @Override public boolean mayPlace(ItemStack stack) { return fits(stack); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int h = 0; h < tier.humidSlots; h++) {
            addSlot(new Slot(container, tier.jarSlots + h, 106 + h * 20, 80) {
                @Override public boolean mayPlace(ItemStack stack) { return humidifier(stack); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        int top = inventoryTop(tier);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, top + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, top + 58));
        addDataSlots(data);
    }

    public static int inventoryTop(Tier tier) { return Math.max(112, 20 + tier.rows() * 22 + 14); }

    private static MenuType<IncubatorMenu> type(Tier tier) {
        return switch (tier) {
            case MINI -> BeetleContent.MINI_MENU.get();
            case STANDARD -> BeetleContent.STANDARD_MENU.get();
            case LARGE -> BeetleContent.LARGE_MENU.get();
        };
    }

    private static IncubatorMenu client(int id, Inventory inventory, Tier tier) {
        return new IncubatorMenu(id, inventory, new SimpleContainer(tier.size()), tier, new SimpleContainerData(7));
    }

    public static IncubatorMenu mini(int id, Inventory inventory) { return client(id, inventory, Tier.MINI); }
    public static IncubatorMenu standard(int id, Inventory inventory) { return client(id, inventory, Tier.STANDARD); }
    public static IncubatorMenu large(int id, Inventory inventory) { return client(id, inventory, Tier.LARGE); }

    private boolean fits(ItemStack stack) {
        return stack.getItem() instanceof VesselItem v && v.volumeMl() <= tier.maxVolume;
    }

    private static boolean humidifier(ItemStack stack) {
        return stack.is(BeetleContent.FLORAL_FOAM.get()) || stack.is(Items.WATER_BUCKET) || stack.is(Items.BUCKET);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (container instanceof BreedingChamberBlockEntity chamber) chamber.adjustTemp(button == 0 ? -1 : 1);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int own = tier.size();
        boolean moved = index < own ? moveItemStackTo(stack, own, slots.size(), true)
                : fits(stack) ? moveItemStackTo(stack, 0, tier.jarSlots, false)
                : humidifier(stack) && moveItemStackTo(stack, tier.jarSlots, own, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) { return container.stillValid(player); }
}
