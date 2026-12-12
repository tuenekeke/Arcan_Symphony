package com.arcansymphony.client;

import com.arcansymphony.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Libro abierto a dos páginas (3 hechizos por página). Cada hechizo muestra su forma y un punto
 * brillante recorre el trazo para enseñar cómo dibujarlo. Si hay más de 6 hechizos, clic en una
 * página para pasar de hoja.
 */
public class GrimoireScreen extends Screen {
    private static final int PAGE_W = 190, ROW_H = 56, BOX = 44, PER_PAGE = 3;
    private int spread;

    public GrimoireScreen() { super(Component.translatable("item.arcansymphony.grimoire")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private int spreads() { return (Spell.values().length + PER_PAGE * 2 - 1) / (PER_PAGE * 2); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        Spell[] spells = Spell.values();
        int h = 30 + PER_PAGE * ROW_H + 14;
        int total = PAGE_W * 2 + 8;
        int x0 = (width - total) / 2, y0 = (height - h) / 2;

        g.fill(x0 - 5, y0 - 5, x0 + total + 5, y0 + h + 5, 0xFF4A2F1B);       // tapas
        g.fill(x0, y0, x0 + PAGE_W, y0 + h, 0xFFE2CB96);                        // página izquierda
        g.fill(x0 + PAGE_W + 8, y0, x0 + total, y0 + h, 0xFFE2CB96);            // página derecha
        g.fill(x0 + PAGE_W, y0, x0 + PAGE_W + 8, y0 + h, 0xFFB89A62);           // lomo
        g.drawCenteredString(font, Component.translatable("item.arcansymphony.grimoire"), width / 2, y0 + 8, 0xFF3A2A1A);
        g.drawCenteredString(font, Component.translatable("screen.arcansymphony.book_hint"), width / 2, y0 + 20, 0xFF6B4E2E);

        long time = System.currentTimeMillis();
        for (int n = 0; n < PER_PAGE * 2; n++) {
            int idx = spread * PER_PAGE * 2 + n;
            if (idx >= spells.length) break;
            Spell s = spells[idx];
            int px = n < PER_PAGE ? x0 : x0 + PAGE_W + 8;
            int ry = y0 + 30 + (n % PER_PAGE) * ROW_H;
            int bx = px + 8, by = ry + 4;
            g.fill(bx - 2, by - 2, bx + BOX + 2, by + BOX + 2, 0xFF4A2F1B);
            g.fill(bx, by, bx + BOX, by + BOX, 0xFF2A2036);

            List<float[]> pts = s.gesture.guide(48);
            int pad = 6, size = BOX - pad * 2;
            for (int k = 1; k < pts.size(); k++) {
                line(g, bx + pad + pts.get(k - 1)[0] * size, by + pad + pts.get(k - 1)[1] * size,
                        bx + pad + pts.get(k)[0] * size, by + pad + pts.get(k)[1] * size, s.color);
            }
            int step = (int) ((time % 2400) / 2400.0 * (pts.size() - 1));
            float[] d = pts.get(step);
            int dx = (int) (bx + pad + d[0] * size), dy = (int) (by + pad + d[1] * size);
            g.fill(dx - 2, dy - 2, dx + 3, dy + 3, 0xFFFFFFFF);

            int tx = bx + BOX + 10;
            g.drawString(font, Component.translatable(s.key()), tx, ry + 6, 0xFF3A2A1A, false);
            List<FormattedCharSequence> lines = font.split(Component.translatable(s.descKey()), PAGE_W - BOX - 28);
            for (int k = 0; k < lines.size() && k < 4; k++) {
                g.drawString(font, lines.get(k), tx, ry + 18 + k * 10, 0xFF5A4028, false);
            }
        }
        if (spreads() > 1) {
            g.drawCenteredString(font, Component.literal("<  " + (spread + 1) + " / " + spreads() + "  >"), width / 2, y0 + h - 10, 0xFF3A2A1A);
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (spreads() > 1) {
            spread = Math.floorMod(spread + (x < width / 2.0 ? -1 : 1), spreads());
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        int steps = (int) Math.max(1, Math.hypot(x2 - x1, y2 - y1));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (x1 + (x2 - x1) * i / steps), y = (int) (y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 2, y + 2, color);
        }
    }
}
