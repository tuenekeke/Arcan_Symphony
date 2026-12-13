package com.arcansymphony.client;

import com.arcansymphony.symphony.Song;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** El partitorio: dos sinfonías por página, con un trozo de su partitura y lo que hace. */
public class SongbookScreen extends Screen {
    private static final int PAGE_W = 190, ROW_H = 84, PER_PAGE = 2;
    private static final int[] COLORS = {0xFF5AA0FF, 0xFF66E08A, 0xFFFFD25A, 0xFFFF6B6B};
    private int spread;

    public SongbookScreen() { super(Component.translatable("item.arcansymphony.songbook")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private int spreads() { return (Song.values().length + PER_PAGE * 2 - 1) / (PER_PAGE * 2); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        Song[] songs = Song.values();
        int h = 40 + PER_PAGE * ROW_H + 14;
        int total = PAGE_W * 2 + 8;
        int x0 = (width - total) / 2, y0 = (height - h) / 2;

        g.fill(x0 - 5, y0 - 5, x0 + total + 5, y0 + h + 5, 0xFF1F4F55);
        g.fill(x0, y0, x0 + PAGE_W, y0 + h, 0xFFEFE3BC);
        g.fill(x0 + PAGE_W + 8, y0, x0 + total, y0 + h, 0xFFEFE3BC);
        g.fill(x0 + PAGE_W, y0, x0 + PAGE_W + 8, y0 + h, 0xFFC4B27A);
        g.drawCenteredString(font, Component.translatable("item.arcansymphony.songbook"), width / 2, y0 + 8, 0xFF2A3A3A);
        g.drawCenteredString(font, Component.translatable("screen.arcansymphony.songbook_hint"), width / 2, y0 + 20, 0xFF4E6B6B);

        for (int n = 0; n < PER_PAGE * 2; n++) {
            int idx = spread * PER_PAGE * 2 + n;
            if (idx >= songs.length) break;
            Song s = songs[idx];
            int px = n < PER_PAGE ? x0 : x0 + PAGE_W + 8;
            int ry = y0 + 36 + (n % PER_PAGE) * ROW_H;
            int sx = px + 10;

            g.drawString(font, Component.translatable(s.key()), sx, ry, 0xFF2A3A3A, false);
            // mini pentagrama con las primeras notas de una muestra
            int sy = ry + 14, sw = PAGE_W - 20;
            g.fill(sx - 2, sy - 6, sx + sw + 2, sy + 3 * 7 + 6, 0xFFF8F0D4);
            for (int l = 0; l < 4; l++) g.fill(sx, sy + l * 7, sx + sw, sy + l * 7 + 1, 0xFF3A2A1A);
            List<Song.Note> sample = s.generate(12345L);
            double span = Math.max(1, sample.get(Math.min(7, sample.size() - 1)).beat());
            for (int i = 0; i < Math.min(8, sample.size()); i++) {
                Song.Note note = sample.get(i);
                int nx = sx + 8 + (int) (note.beat() / span * (sw - 20));
                int ny = sy + (4 - note.line()) * 7;
                g.fill(nx - 2, ny - 2, nx + 3, ny + 3, COLORS[note.line() - 1]);
                g.fill(nx + 2, ny - 8, nx + 3, ny, 0xFF1E1624);
            }
            List<FormattedCharSequence> lines = font.split(Component.translatable(s.descKey()), PAGE_W - 20);
            for (int k = 0; k < lines.size() && k < 3; k++) {
                g.drawString(font, lines.get(k), sx, ry + 46 + k * 10, 0xFF3F5555, false);
            }
        }
        if (spreads() > 1) {
            g.drawCenteredString(font, Component.literal("<  " + (spread + 1) + " / " + spreads() + "  >"), width / 2, y0 + h - 10, 0xFF2A3A3A);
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
}
