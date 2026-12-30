package com.example.beetle.recipe;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.Random;

/** Ghép hũ rỗng với đúng số phần mùn (500/800: 1, 1400: 2, 3200: 4) thành hũ đổ mùn sẵn. */
public class JarFillRecipe extends CustomRecipe {
    public JarFillRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private record Parts(ItemStack jar, Vessel.Substrate soil) {}

    private static Parts find(CraftingContainer grid) {
        ItemStack jar = null;
        Vessel.Substrate soil = null;
        int soils = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            Vessel.Substrate s = VesselItem.substrateOf(stack);
            if (s != null) {
                if (soil != null && soil != s) return null;
                soil = s;
                soils++;
            } else if (jar == null && stack.getItem() instanceof VesselItem v && v.kind() == Vessel.Kind.JAR) {
                Vessel vessel = VesselItem.read(stack);
                if (vessel.hasSubstrate() || !vessel.beetles.isEmpty()) return null;
                jar = stack;
            } else {
                return null;
            }
        }
        if (jar == null || soil == null) return null;
        return soils == RearingBoxBlockEntity.soilsFor(((VesselItem) jar.getItem()).volumeMl())
                ? new Parts(jar, soil) : null;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) { return find(grid) != null; }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        Parts parts = find(grid);
        if (parts == null) return ItemStack.EMPTY;
        ItemStack out = parts.jar().copy();
        out.setCount(1);
        Vessel vessel = VesselItem.read(out);
        vessel.fill(parts.soil(), 22, new Random());
        VesselItem.write(out, vessel);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }

    @Override
    public RecipeSerializer<?> getSerializer() { return BeetleContent.JAR_FILL.get(); }
}
