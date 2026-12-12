package com.arcansymphony.client;

import com.arcansymphony.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Libro con la forma de cada hechizo; un punto brillante recorre el trazo para enseñar cómo dibujarlo. */
public class GrimoireScreen extends Screen {
    private static final int PAGE_W = 280, ROW_H = 56, BOX = 44;

    public GrimoireScreen() { super(Component.translatable("item.arcansymphony.grimoire")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        Spell[] spells = Spell.values();
        int h = 34 + spells.length * ROW_H + 8;
        int x0 = (width - PAGE_W) / 2, y0 = (height - h) / 2;

        g.fill(x0 - 4, y0 - 4, x0 + PAGE_W + 4, y0 + h + 4, 0xFF4A2F1B);
        g.fill(x0, y0, x0 + PAGE_W, y0 + h, 0xFFE2CB96);
        g.fill(x0 + PAGE_W / 2 - 1, y0, x0 + PAGE_W / 2 + 1, y0 + h, 0xFFC9AE74);
        g.drawCenteredString(font, Component.translatable("item.arcansymphony.grimoire"), width / 2, y0 + 8, 0xFF3A2A1A);
        g.drawCenteredString(font, Component.translatable("screen.arcansymphony.book_hint"), width / 2, y0 + 20, 0xFF6B4E2E);

        long time = System.currentTimeMillis();
        for (int i = 0; i < spells.length; i++) {
            Spell s = spells[i];
            int ry = y0 + 34 + i * ROW_H;
            int bx = x0 + 10, by = ry + 4;
            g.fill(bx - 2, by - 2, bx + BOX + 2, by + BOX + 2, 0xFF4A2F1B);
            g.fill(bx, by, bx + BOX, by + BOX, 0xFF2A2036);

            List<float[]> pts = s.gesture.guide(48);
            int pad = 6, size = BOX - pad * 2;
            for (int k = 1; k < pts.size(); k++) {
                line(g, bx + pad + pts.get(k - 1)[0] * size, by + pad + pts.get(k - 1)[1] * size,
                        bx + pad + pts.get(k)[0] * size, by + pad + pts.get(k)[1] * size, s.color);
            }
            // punto que recorre el trazo
            int idx = (int) ((time % 2400) / 2400.0 * (pts.size() - 1));
            float[] d = pts.get(idx);
            int dx = (int) (bx + pad + d[0] * size), dy = (int) (by + pad + d[1] * size);
            g.fill(dx - 2, dy - 2, dx + 3, dy + 3, 0xFFFFFFFF);

            g.drawString(font, Component.translatable(s.key()), x0 + BOX + 24, ry + 6, 0xFF3A2A1A, false);
            List<FormattedCharSequence> lines = font.split(Component.translatable(s.descKey()), PAGE_W - BOX - 40);
            for (int k = 0; k < lines.size() && k < 3; k++) {
                g.drawString(font, lines.get(k), x0 + BOX + 24, ry + 20 + k * 10, 0xFF5A4028, false);
            }
        }
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        int steps = (int) Math.max(1, Math.hypot(x2 - x1, y2 - y1));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (x1 + (x2 - x1) * i / steps), y = (int) (y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 2, y + 2, color);
        }
    }
}
