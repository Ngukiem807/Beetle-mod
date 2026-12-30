package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Genome;
import com.example.beetle.core.SizeModel;
import com.example.beetle.core.Species;
import com.example.beetle.item.MeasureToolItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Màn hình điện tử của cân, thước kẹp và máy phân tích gen. */
public class MeasureScreen extends Screen {
    private final BeetleData data;
    private final MeasureToolItem.Kind kind;

    public MeasureScreen(BeetleData data, MeasureToolItem.Kind kind) {
        super(Component.literal("Đo"));
        this.data = data;
        this.kind = kind;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        List<String> lines = lines();
        int w = 220, h = 34 + lines.size() * 12, x = (width - w) / 2, y = (height - h) / 2;
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF37474F);
        g.fill(x, y, x + w, y + h, 0xFF10261A);
        g.drawString(font, data.species.vi, x + 6, y + 5, 0xFFFFFF, false);
        g.drawString(font, data.species.latin, x + 6, y + 16, 0x8FBF9F, false);
        int line = y + 30;
        for (String s : lines) {
            g.drawString(font, s, x + 6, line, 0x7CFF9E, false);
            line += 12;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private List<String> lines() {
        List<String> out = new ArrayList<>();
        Species s = data.species;
        boolean male = data.sex == BeetleData.Sex.MALE;
        String sex = male ? "♂ đực" : "♀ cái";
        switch (kind) {
            case SCALE -> {
                out.add(String.format(Locale.ROOT, "CÂN: %.1f g   %s", data.weight, sex));
                out.add(data.stageLabel());
                if (data.stage.isFeedingLarva()) {
                    double p = data.weight / (male ? s.maleMaxW : s.femaleMaxW);
                    out.add("Hạng ấu trùng: " + (p >= 1.1 ? "S" : p >= 0.95 ? "A" : p >= 0.75 ? "B" : "C"));
                    out.add("Hũ L3 tối thiểu: " + s.minJarMl + " ml");
                }
                out.add(String.format(Locale.ROOT, "Sức khoẻ: %.0f", data.health));
                if (data.shockDays > 0) out.add("CẢNH BÁO: sốc vi sinh");
                if (data.stress > 0.3) out.add("CẢNH BÁO: căng thẳng (nguy cơ dị tật)");
                if (data.cellBroken && !data.artificialCell) out.add("CẢNH BÁO: kén đã sập");
            }
            case CALIPER -> {
                if (data.sizeMm <= 0) {
                    out.add("Chưa vũ hoá: chưa đo được chiều dài.");
                    break;
                }
                out.add(String.format(Locale.ROOT, "DÀI: %.1f mm   %s", data.sizeMm, sex));
                out.add("Hạng: " + SizeModel.rank(data));
                out.add(String.format(Locale.ROOT, "Loài này: %.0f - %.1f mm",
                        male ? s.maleMinMm : s.femaleMaxMm * 0.55, male ? s.maleMaxMm : s.femaleMaxMm));
                if (male && s.hasWeapon()) {
                    out.add("Sừng/kìm: " + (SizeModel.percentile(data) < 0.4 ? "dạng đực nhỏ"
                            : SizeModel.percentile(data) < 0.7 ? "dạng trung" : "dạng đực lớn"));
                }
                if (data.deformed) out.add("Dị tật: " + data.deformity.label);
            }
            case GENES -> {
                Genome gene = data.genome;
                out.add("Mắt: " + gene.eye().label + "   Màu: " + gene.color().label);
                out.add("Dáng sừng: " + gene.hornShape().label + (male && s.hasWeapon() ? "" : " (không biểu hiện)"));
                out.add(String.format(Locale.ROOT, "Tiềm năng size: %.0f%%", gene.sizeScore() * 100));
                out.add(String.format(Locale.ROOT, "Gene sừng dài %.0f%% | thân mập %.0f%%",
                        gene.hornScore() * 100, gene.buildScore() * 100));
                List<String> hidden = gene.carried();
                out.add(hidden.isEmpty() ? "Gene lặn: không" : "Gene lặn đang mang:");
                for (String h : hidden) out.add("  • " + h);
                out.add(data.generationLabel());
            }
        }
        return out;
    }
}
