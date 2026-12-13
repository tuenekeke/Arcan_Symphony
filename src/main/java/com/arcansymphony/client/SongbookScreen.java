package com.arcansymphony.client;

import com.arcansymphony.symphony.NoteSpell;
import com.arcansymphony.symphony.Song;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * El partitorio. Primera hoja doble: las sinfonías (se tocan en el pentagrama y son muy poderosas).
 * Segunda hoja doble: las notas que se dibujan con la flauta (hechizos pequeños).
 */
public class SongbookScreen extends Screen {
    private static final int PAGE_W = 190, ROW_H = 88, PER_PAGE = 2;
    private static final int[] COLORS = {0xFF5AA0FF, 0xFF66E08A, 0xFFFFD25A, 0xFFFF6B6B};
    private int spread;

    public SongbookScreen() { super(Component.translatable("item.arcansymphony.songbook")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int h = 40 + PER_PAGE * ROW_H + 14;
        int total = PAGE_W * 2 + 8;
        int x0 = (width - total) / 2, y0 = (height - h) / 2;

        g.fill(x0 - 5, y0 - 5, x0 + total + 5, y0 + h + 5, 0xFF1F4F55);
        g.fill(x0, y0, x0 + PAGE_W, y0 + h, 0xFFEFE3BC);
        g.fill(x0 + PAGE_W + 8, y0, x0 + total, y0 + h, 0xFFEFE3BC);
        g.fill(x0 + PAGE_W, y0, x0 + PAGE_W + 8, y0 + h, 0xFFC4B27A);
        g.drawCenteredString(font, Component.translatable("item.arcansymphony.songbook"), width / 2, y0 + 8, 0xFF2A3A3A);
        g.drawCenteredString(font, Component.translatable(spread == 0 ? "screen.arcansymphony.songbook_hint"
                : "screen.arcansymphony.notes_hint"), width / 2, y0 + 20, 0xFF4E6B6B);

        if (spread == 0) {
            Song[] songs = Song.values();
            for (int n = 0; n < PER_PAGE * 2 && n < songs.length; n++) drawSong(g, songs[n], n, x0, y0);
        } else {
            NoteSpell[] notes = NoteSpell.values();
            for (int n = 0; n < PER_PAGE * 2 && n < notes.length; n++) drawNote(g, notes[n], n, x0, y0);
        }
        g.drawCenteredString(font, Component.literal("<  " + (spread + 1) + " / 2  >"), width / 2, y0 + h - 10, 0xFF2A3A3A);
    }

    private int pageX(int n, int x0) { return n < PER_PAGE ? x0 : x0 + PAGE_W + 8; }
    private int rowY(int n, int y0) { return y0 + 36 + (n % PER_PAGE) * ROW_H; }

    private void drawSong(GuiGraphics g, Song s, int n, int x0, int y0) {
        int sx = pageX(n, x0) + 10, ry = rowY(n, y0);
        g.drawString(font, Component.translatable(s.key()), sx, ry, 0xFF2A3A3A, false);
        // mini pentagrama con las primeras notas de una muestra
        int sy = ry + 16, sw = PAGE_W - 20;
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
        for (int k = 0; k < lines.size() && k < 4; k++) {
            g.drawString(font, lines.get(k), sx, ry + 50 + k * 10, 0xFF3F5555, false);
        }
    }

    private void drawNote(GuiGraphics g, NoteSpell s, int n, int x0, int y0) {
        int px = pageX(n, x0), ry = rowY(n, y0), box = 44;
        int bx = px + 8, by = ry + 4;
        g.fill(bx - 2, by - 2, bx + box + 2, by + box + 2, 0xFF1F4F55);
        g.fill(bx, by, bx + box, by + box, 0xFF1E2430);
        List<float[]> gp = s.gesture.guide(48);
        int pad = 6, size = box - pad * 2;
        for (int k = 1; k < gp.size(); k++) {
            line(g, bx + pad + gp.get(k - 1)[0] * size, by + pad + gp.get(k - 1)[1] * size,
                    bx + pad + gp.get(k)[0] * size, by + pad + gp.get(k)[1] * size, s.color);
        }
        float[] dot = gp.get((int) ((System.currentTimeMillis() % 2400) / 2400.0 * (gp.size() - 1)));
        int dx = (int) (bx + pad + dot[0] * size), dy = (int) (by + pad + dot[1] * size);
        g.fill(dx - 2, dy - 2, dx + 3, dy + 3, 0xFFFFFFFF);

        int tx = bx + box + 10;
        g.drawString(font, Component.translatable(s.key()), tx, ry + 6, 0xFF2A3A3A, false);
        List<FormattedCharSequence> lines = font.split(Component.translatable(s.descKey()), PAGE_W - box - 28);
        for (int k = 0; k < lines.size() && k < 5; k++) {
            g.drawString(font, lines.get(k), tx, ry + 18 + k * 10, 0xFF3F5555, false);
        }
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        int steps = (int) Math.max(1, Math.hypot(x2 - x1, y2 - y1));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (x1 + (x2 - x1) * i / steps), y = (int) (y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 2, y + 2, color);
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        spread = 1 - spread;
        return true;
    }
}
