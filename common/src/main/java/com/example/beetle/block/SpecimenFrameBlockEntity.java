package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.SizeModel;
import com.example.beetle.item.BeetleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tiêu bản ghim: chỉ nhận bọ đã chết và ngâm cồn. */
public class SpecimenFrameBlockEntity extends BeetleBlockEntity {
    private BeetleData specimen;
    private boolean spread;

    public SpecimenFrameBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.FRAME_BE.get(), pos, state);
    }

    public BeetleData specimen() { return specimen; }
    public boolean spread() { return spread; }

    @Override public void serverTick() {}

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.MAGNIFIER.get()) && specimen != null) {
            say(player, String.format(Locale.ROOT, "%s (%s) %s | %.1f mm hạng %s | %s%s",
                    specimen.species.vi, specimen.species.latin,
                    specimen.sex == BeetleData.Sex.MALE ? "♂" : "♀", specimen.sizeMm, SizeModel.rank(specimen),
                    specimen.generationLabel(), specimen.wins > 0 ? " | thắng sumo " + specimen.wins : ""));
            return true;
        }
        if (!stack.is(BeetleContent.BEETLE.get())) return false;
        BeetleData b = BeetleItem.read(stack);
        if (specimen != null) say(player, "Khung đã có tiêu bản.");
        else if (b == null || b.isAlive() || !b.preserved) say(player, "Chỉ ghim được mẫu chết đã ngâm cồn.");
        else if (!b.stage.isImago()) say(player, "Tiêu bản cần bọ trưởng thành.");
        else {
            specimen = b;
            consume(stack, player);
            sync(0);
        }
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (specimen == null) {
            say(player, "Khung trống. Dùng mẫu đã ngâm cồn lên khung.");
        } else if (sneaking) {
            spread = !spread;
            sync(0);
        } else {
            say(player, specimen.species.vi + " (" + specimen.species.latin + "). Soi kính lúp để đọc nhãn.");
        }
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        if (specimen != null) out.add(BeetleContent.beetleStack(specimen));
        specimen = null;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (specimen != null) tag.put("Specimen", specimen.save());
        tag.putBoolean("Spread", spread);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        specimen = tag.contains("Specimen") ? BeetleData.load(tag.getCompound("Specimen")) : null;
        spread = tag.getBoolean("Spread");
    }
}
