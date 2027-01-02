package com.example.beetle.client;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.block.EggBoxBlockEntity;
import com.example.beetle.block.MatingBoxBlockEntity;
import com.example.beetle.core.Mutation;
import com.example.beetle.core.Observe;
import com.example.beetle.core.Stage;
import net.minecraft.util.FormattedCharSequence;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/** Bảng theo dõi hũ, hộp, khay (đặt ngoài hoặc đang cầm): thức ăn, độ ẩm bằng số và lời nhắc. */
public class VesselScreen extends Screen {
    private final BlockPos pos;
    private final InteractionHand hand;

    public VesselScreen(BlockPos pos) { this(pos, null); }
    public VesselScreen(InteractionHand hand) { this(null, hand); }

    private VesselScreen(BlockPos pos, InteractionHand hand) {
        super(Component.literal("Hộp nuôi"));
        this.pos = pos;
        this.hand = hand;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** Chỉ khi cầm kính lúp mới thấy chỉ số của bọ và ấu trùng. */
    private boolean holdingLens() {
        return minecraft.player.getMainHandItem().is(BeetleContent.MAGNIFIER.get())
                || minecraft.player.getOffhandItem().is(BeetleContent.MAGNIFIER.get());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        Vessel v = null;
        BeetleContainerBlockEntity box = null;
        String title = "Hũ nuôi";
        if (pos != null) {
            if (minecraft.level.getBlockEntity(pos) instanceof BeetleContainerBlockEntity be) {
                box = be;
                title = be.getBlockState().getBlock().getName().getString();
                if (be instanceof RearingBoxBlockEntity jar) v = jar.vessel();
            }
        } else {
            ItemStack stack = minecraft.player.getItemInHand(hand);
            if (stack.getItem() instanceof VesselItem) {
                v = VesselItem.read(stack);
                title = stack.getHoverName().getString();
            }
        }
        if (v == null && box == null) {
            onClose();
            return;
        }
        List<BeetleData> list = v != null ? v.beetles : box.beetles();
        int eggs = (int) list.stream().filter(b -> b.stage == Stage.EGG).count();
        List<BeetleData> others = list.stream().filter(b -> b.stage != Stage.EGG).toList();
        boolean detail = holdingLens();
        int cards = detail ? Math.min(3, others.size()) : 0;

        int w = 256, h = 126 + cards * 34, x = (width - w) / 2, y = (height - h) / 2;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF8D6E40);
        g.fill(x, y, x + w, y + h, 0xF4241C14);
        g.fill(x, y, x + w, y + 16, 0xFF5D4037);
        text(g, title, x + 6, y + 4, -1);
        int line = y + 21;

        if (box instanceof EggBoxBlockEntity || box instanceof MatingBoxBlockEntity) {
            for (FormattedCharSequence part : font.split(Component.literal(box.headerText()), w - 12)) {
                g.drawString(font, part, x + 6, line, 0xFFFFD27F, false);
                line += 10;
            }
            line += 3;
        } else if (v != null && v.kind != Vessel.Kind.CELL) {
            text(g, v.volumeMl + " ml | " + v.substrate.label, x + 6, line, 0xFFFFD27F);
            line += 13;
        }
        double humidity = v != null ? v.humidity : box.humidity();
        if (v != null && v.kind != Vessel.Kind.CELL && v.hasSubstrate()) {
            bar(g, x + 6, line, "Thức ăn", v.food * 100, v.food < 0.3 ? 0xFFFF8A65 : 0xFF8BC34A);
            text(g, v.food < 0.3 ? "Nên thay mùn ngay" : v.food < 0.5 ? "Chuẩn bị mùn mới" : "Còn đủ ăn",
                    x + 62, line + 10, v.food < 0.3 ? 0xFFFF8A65 : 0xFF9E9E9E);
            line += 22;
        }
        boolean badHumidity = humidity > 78 || humidity < 55;
        bar(g, x + 6, line, "Độ ẩm", humidity, badHumidity ? 0xFFE57373 : 0xFF4FC3F7);
        text(g, humidity < 55 ? "Cần cấp ẩm" : humidity > 78 ? "Quá ẩm, thấm bớt" : "Vừa (55-78%)",
                x + 62, line + 10, badHumidity ? 0xFFE57373 : 0xFF9E9E9E);
        line += 22;
        if (v != null) {
            String flags = (v.acclimated ? "Đã cấy vi sinh  " : "") + (v.mites ? "CÓ MẠT  " : "")
                    + (v.locked ? "Có giữ ẩm  " : "") + (v.kinshi() && !v.holeCarved ? "Chưa khoét lỗ" : "");
            if (!flags.isEmpty()) {
                text(g, flags, x + 6, line, 0xFFFFCC80);
                line += 12;
            }
        }
        text(g, "Bên trong: " + others.size() + " con" + (eggs > 0 ? ", " + eggs + " trứng" : ""), x + 6, line, -1);
        line += 12;
        if (!detail && !others.isEmpty()) {
            text(g, "Cầm kính lúp để soi tình trạng từng con.", x + 6, line, 0xFF9E9E9E);
        }
        for (int i = 0; i < cards; i++) {
            BeetleData b = others.get(i);
            g.fill(x + 4, line - 1, x + w - 4, line + 32, 0x40FFFFFF);
            boolean sexed = b.stage.ordinal() >= Stage.PUPA.ordinal();
            String name = (b.mutation == Mutation.NONE ? b.species.vi : "★ " + b.mutation.displayName(b.species))
                    + (sexed ? b.sex == BeetleData.Sex.MALE ? " ♂" : " ♀" : "");
            text(g, name, x + 8, line + 1, 0xFFFFE0A3);
            String state = !b.isAlive() ? "Đã chết" : b.shockDays > 0 ? "SỐC VI SINH"
                    : b.cellBroken && !b.artificialCell ? "KÉN SẬP" : b.deformed ? b.deformity.label
                    : b.sire != null ? "còn " + b.eggsLeft + " trứng" : "";
            text(g, b.stage.label, x + 8, line + 11, -1);
            text(g, state, x + 110, line + 11, !b.isAlive() || b.shockDays > 0 ? 0xFFFF8A65 : 0xFFBDBDBD);
            small(g, x + 8, line + 23, Observe.progress(b), 0xFFFFCA28);
            small(g, x + 132, line + 23, b.health / 100, b.health < 40 ? 0xFFFF7043 : 0xFF66BB6A);
            line += 34;
        }
        if (cards > 0) text(g, "vàng: tiến độ   xanh: sức khoẻ", x + 6, line, 0xFF757575);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void small(GuiGraphics g, int x, int y, double part, int color) {
        g.fill(x, y, x + 112, y + 5, 0xFF111111);
        g.fill(x, y, x + (int) (112 * Math.max(0, Math.min(1, part))), y + 5, color);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void bar(GuiGraphics g, int x, int y, String label, double percent, int color) {
        text(g, label, x, y, -1);
        g.fill(x + 56, y, x + 206, y + 8, 0xFF111111);
        g.fill(x + 56, y, x + 56 + (int) (1.5 * Math.max(0, Math.min(100, percent))), y + 8, color);
        text(g, String.format(Locale.ROOT, "%.0f%%", percent), x + 212, y, -1);
    }
}
