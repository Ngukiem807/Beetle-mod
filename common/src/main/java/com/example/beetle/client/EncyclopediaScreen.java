package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Records;
import com.example.beetle.core.Species;
import com.example.beetle.core.SpeciesNotes;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sổ tay bách khoa: ba phân họ, cẩm nang nuôi và kỷ lục cá nhân. */
public class EncyclopediaScreen extends Screen {
    private static final String[] TABS = {"Bọ hung", "Kẹp kìm", "Bọ hoa", "Cẩm nang", "Kỷ lục"};
    private static final int WIDTH = 312, HEIGHT = 222, ROWS = 13, ROW_HEIGHT = 12, LINES = 17;
    private static final int GUIDE = 3, RECORDS = 4;

    private final InteractionHand hand;
    private final List<List<Species>> families = new ArrayList<>();
    private int tab, page;
    private Species selected = Species.HERCULES;
    private CompoundTag cachedTag;
    private Records records = new Records();
    private List<Line> guide = List.of();

    private record Line(FormattedCharSequence text, int color) {}

    public EncyclopediaScreen(InteractionHand hand) {
        super(Component.literal("Sổ tay bách khoa"));
        this.hand = hand;
        for (Species.Family family : Species.Family.values()) {
            List<Species> list = new ArrayList<>();
            for (Species s : Species.values()) if (s.family == family) list.add(s);
            families.add(list);
        }
    }

    private int left() { return (width - WIDTH) / 2; }
    private int top() { return (height - HEIGHT) / 2; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.literal(TABS[i]), b -> {
                tab = index;
                page = 0;
                if (index < families.size()) selected = families.get(index).get(0);
            }).bounds(left() + 4 + i * 61, top() + 3, 60, 16).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(left() + 6, top() + HEIGHT - 18, 24, 14).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(left() + 76, top() + HEIGHT - 18, 24, 14).build());
        List<Line> wrapped = new ArrayList<>();
        for (String text : GuideText.LINES) {
            boolean title = text.startsWith("#");
            for (FormattedCharSequence part : font.split(Component.literal(title ? text.substring(1) : text), WIDTH - 20)) {
                wrapped.add(new Line(part, title ? 0xFFFFD27F : 0xFFE8E0D0));
            }
        }
        guide = wrapped;
    }

    private int pages() {
        if (tab == GUIDE) return Math.max(1, (guide.size() + LINES - 1) / LINES);
        if (tab == RECORDS) return Math.max(1, (records.seenCount() + LINES - 2) / (LINES - 1));
        return (families.get(tab).size() + ROWS - 1) / ROWS;
    }

    private void turn(int delta) { page = Math.floorMod(page + delta, pages()); }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        turn(amount > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (tab >= families.size()) return false;
        int x = (int) mouseX - left() - 6, y = (int) mouseY - top() - 24;
        if (x < 0 || x >= 96 || y < 0) return false;
        int index = page * ROWS + y / ROW_HEIGHT;
        if (y / ROW_HEIGHT >= ROWS || index >= families.get(tab).size()) return false;
        selected = families.get(tab).get(index);
        return true;
    }

    private void readRecords() {
        if (minecraft == null || minecraft.player == null) return;
        CompoundTag tag = minecraft.player.getItemInHand(hand).getTag();
        if (tag != null && tag != cachedTag && tag.contains("Records")) {
            cachedTag = tag;
            records = Records.load(tag.getCompound("Records"));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        readRecords();
        int x = left(), y = top();
        g.fill(x, y, x + WIDTH, y + HEIGHT, 0xF4241C14);
        g.fill(x, y + 21, x + WIDTH, y + 22, 0xFF8D6E40);
        if (tab == GUIDE) guidePage(g, x, y);
        else if (tab == RECORDS) recordPage(g, x, y);
        else speciesPage(g, x, y);
        text(g, (page + 1) + "/" + pages(), x + 42, y + HEIGHT - 15, 0xFFBCAAA4);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void guidePage(GuiGraphics g, int x, int y) {
        for (int i = 0; i < LINES && page * LINES + i < guide.size(); i++) {
            Line line = guide.get(page * LINES + i);
            g.drawString(font, line.text(), x + 10, y + 27 + i * 10, line.color(), false);
        }
    }

    private void recordPage(GuiGraphics g, int x, int y) {
        text(g, "Đã gặp " + records.seenCount() + "/80 loài   (tên | đực | cái | ấu trùng)", x + 10, y + 27, 0xFFFFD27F);
        List<Species> seen = new ArrayList<>();
        for (Species s : Species.values()) if (records.get(s) != null) seen.add(s);
        int per = LINES - 1;
        for (int i = 0; i < per && page * per + i < seen.size(); i++) {
            Species s = seen.get(page * per + i);
            Records.Entry e = records.get(s);
            int line = y + 39 + i * 10;
            text(g, font.plainSubstrByWidth(s.vi, 120), x + 10, line, 0xFFFFFFFF);
            text(g, mm(e.male), x + 134, line, 0xFF90CAF9);
            text(g, mm(e.female), x + 190, line, 0xFFF48FB1);
            text(g, e.weight > 0 ? String.format(Locale.ROOT, "%.1f g", e.weight) : "-", x + 250, line, 0xFFA5D6A7);
        }
        if (seen.isEmpty()) text(g, "Chưa có kỷ lục. Bắt, cân hoặc đo bọ để ghi.", x + 10, y + 45, 0xFF9E9E9E);
    }

    private void speciesPage(GuiGraphics g, int x, int y) {
        List<Species> list = families.get(tab);
        for (int i = 0; i < ROWS && page * ROWS + i < list.size(); i++) {
            Species s = list.get(page * ROWS + i);
            int line = y + 24 + i * ROW_HEIGHT;
            if (s == selected) g.fill(x + 4, line - 1, x + 104, line + 10, 0xFF5D4037);
            text(g, (records.get(s) != null ? "✔" : " ") + font.plainSubstrByWidth(s.vi, 88), x + 6, line,
                    s == selected ? 0xFFFFE0A3 : 0xFFD7CCC8);
        }
        g.fill(x + 106, y + 24, x + 107, y + HEIGHT - 4, 0xFF5D4037);
        details(g, selected, x + 112, y + 26);
    }

    private void details(GuiGraphics g, Species s, int x, int y) {
        text(g, font.plainSubstrByWidth(s.vi, 194), x, y, 0xFFFFD27F);
        text(g, font.plainSubstrByWidth(s.latin, 194), x, y + 10, 0xFF9E9E9E);
        model(g, s, x + 97, y + 45);
        int line = y + 70;
        line = info(g, x, line, "Hũ L3 tối thiểu " + s.minJarMl + " ml | "
                + (s.needsWood() ? "mùn hoặc Kinshi" : "mùn Flake"), 0xFFFFFFFF);
        line = info(g, x, line, String.format(Locale.ROOT, "%.0f-%.0f°C | ẩm %.0f-%.0f%%",
                s.tempLo, s.tempHi, s.humidLo, s.humidHi), 0xFFB3E5FC);
        line = info(g, x, line, String.format(Locale.ROOT, "♂ %.0f-%.0f mm | ♀ tới %.0f mm",
                s.maleMinMm, s.maleMaxMm, s.femaleMaxMm), 0xFFC5E1A5);
        line = info(g, x, line, String.format(Locale.ROOT, "L3 %d ngày, ~%.0f g | sống %d ngày",
                s.l3Days, s.maleMaxW, s.adultDays), 0xFFE0E0E0);
        line = info(g, x, line, "Biome: " + Habitat.describe(s), 0xFFFFCC80);
        line = info(g, x, line, SpeciesNotes.of(s), 0xFFBCAAA4);
        Records.Entry e = records.get(s);
        info(g, x, line, e == null ? "Kỷ lục: chưa gặp" : String.format(Locale.ROOT, "Kỷ lục: ♂ %s ♀ %s | %.1f g",
                mm(e.male), mm(e.female), e.weight), 0xFF80DEEA);
    }

    private int info(GuiGraphics g, int x, int y, String s, int color) {
        for (FormattedCharSequence part : font.split(Component.literal(s), 196)) {
            if (y > top() + HEIGHT - 12) break;
            g.drawString(font, part, x, y, color, false);
            y += 9;
        }
        return y + 1;
    }

    /** Model xoay của con đực, co cho vừa khung. */
    private void model(GuiGraphics g, Species s, int cx, int cy) {
        BeetleRig rig = BeetleRig.get(s.name().toLowerCase(Locale.ROOT) + "_m");
        float time = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() % 72000L;
        float pixels = 52 / Math.max(0.4f, rig.length());
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 200);
        pose.scale(pixels, -pixels, pixels);
        pose.mulPose(Axis.XP.rotationDegrees(55));
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f));
        Lighting.setupForEntityInInventory();
        BeetleData sample = new BeetleData();
        sample.species = s;
        sample.sex = BeetleData.Sex.MALE;
        rig.render(pose, g.bufferSource(), 0xF000F0, OverlayTexture.NO_OVERLAY,
                new BeetleRig.Anim(time, 0, 0, 0, false, s.metallic), "adult", BeetleLook.of(sample));
        g.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    private static String mm(double value) {
        return value > 0 ? String.format(Locale.ROOT, "%.1f", value) : "-";
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }
}
