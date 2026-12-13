package com.arcansymphony.client;

import com.arcansymphony.net.Net;
import com.arcansymphony.symphony.Song;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Pentagrama de 4 líneas. Las notas viajan de derecha a izquierda y hay que pulsar la tecla de su
 * línea cuando cruzan la barra: 0 = línea 4 (arriba), O = 3, K = 2, M = 1 (abajo).
 */
public class SymphonyScreen extends Screen {
    private static final int PW = 380, PH = 132, GAP = 20, HIT_OFF = 74;
    private static final long WINDOW_MS = 170;
    private static final int[] COLORS = {0xFF5AA0FF, 0xFF66E08A, 0xFFFFD25A, 0xFFFF6B6B}; // líneas 1..4
    private static final String[] LABELS = {"M", "K", "O", "0"};                            // líneas 1..4
    private static final int[] SEMI = {0, 4, 7, 12};                                          // do, mi, sol, do'

    private final Song song;
    private final List<Song.Note> notes;
    private final boolean[] resolved, hit;
    private final boolean[] down = new boolean[4];
    private final long[] flash = new long[4];
    private long startMs = -1, endAt = -1;
    private int hits, misses, resolvedCount;
    private boolean finished, success;

    public SymphonyScreen(int songIndex, long seed) {
        super(Component.translatable("item.arcansymphony.ivory_flute"));
        this.song = Song.byId(songIndex);
        this.notes = song.generate(seed);
        this.resolved = new boolean[notes.size()];
        this.hit = new boolean[notes.size()];
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private long now() {
        if (startMs < 0) startMs = System.currentTimeMillis();
        return System.currentTimeMillis() - startMs;
    }

    private static int lineOfKey(int key) {
        return switch (key) {
            case GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_KP_0 -> 4;
            case GLFW.GLFW_KEY_O -> 3;
            case GLFW.GLFW_KEY_K -> 2;
            case GLFW.GLFW_KEY_M -> 1;
            default -> 0;
        };
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int line = lineOfKey(key);
        if (line == 0) return super.keyPressed(key, scan, mods);
        if (down[line - 1]) return true;           // ignora la repetición al mantener pulsada
        down[line - 1] = true;
        if (!finished) press(line);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        int line = lineOfKey(key);
        if (line == 0) return super.keyReleased(key, scan, mods);
        down[line - 1] = false;
        return true;
    }

    private void press(int line) {
        long t = now();
        flash[line - 1] = System.currentTimeMillis();
        int best = -1;
        long bestDiff = Long.MAX_VALUE;
        for (int i = 0; i < notes.size(); i++) {
            if (resolved[i] || notes.get(i).line() != line) continue;
            long diff = Math.abs(song.noteTimeMs(notes.get(i)) - t);
            if (diff <= WINDOW_MS && diff < bestDiff) { best = i; bestDiff = diff; }
        }
        if (best >= 0) {
            resolved[best] = true;
            hit[best] = true;
            hits++;
            resolvedCount++;
            play(true, line);
        } else {
            misses++;
            play(false, line);
        }
        checkEnd();
    }

    private void play(boolean good, int line) {
        var sm = Minecraft.getInstance().getSoundManager();
        if (good) {
            float pitch = (float) Math.pow(2, SEMI[line - 1] / 12.0);
            sm.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_FLUTE.value(), pitch));
        } else {
            sm.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f));
        }
    }

    private void checkEnd() {
        if (finished) return;
        int max = Song.maxMisses(notes.size());
        if (misses > max) { finish(false); return; }
        if (resolvedCount >= notes.size()) finish(true);
    }

    private void finish(boolean ok) {
        finished = true;
        success = ok;
        endAt = System.currentTimeMillis();
        Net.CHANNEL.sendToServer(new Net.Perform(ok ? hits : -1));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                ok ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.value(), ok ? 1f : 0.5f));
    }

    private void tickNotes() {
        if (finished) return;
        long t = now();
        for (int i = 0; i < notes.size(); i++) {
            if (!resolved[i] && t > song.noteTimeMs(notes.get(i)) + WINDOW_MS) {
                resolved[i] = true;
                resolvedCount++;
                misses++;
            }
        }
        checkEnd();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        tickNotes();
        if (finished && System.currentTimeMillis() - endAt > 2200) { onClose(); return; }

        long t = now();
        int px = (width - PW) / 2, py = Math.max(10, height - PH - 70);
        int hitX = px + HIT_OFF;
        int top = py + 26;

        // título y descripción
        g.drawCenteredString(font, Component.translatable(song.key()), width / 2, py - 40, 0xFFFFE08A);
        g.drawCenteredString(font, Component.translatable(song.descKey()), width / 2, py - 28, 0xFFC8C0D8);
        long toStart = Song.LEAD_MS - t;
        if (!finished && toStart > 0) {
            g.drawCenteredString(font, Component.translatable("screen.arcansymphony.ready", (toStart + 999) / 1000),
                    width / 2, py - 14, 0xFFFFFFFF);
        }

        // papel y pentagrama
        g.fill(px - 3, py - 3, px + PW + 3, py + PH + 3, 0xFF4A2F1B);
        g.fill(px, py, px + PW, py + PH, 0xFFE9D8AC);
        for (int line = 4; line >= 1; line--) {
            int y = top + (4 - line) * GAP;
            g.fill(px + 8, y, px + PW - 8, y + 1, 0xFF3A2A1A);
            g.drawCenteredString(font, LABELS[line - 1], px + 22, y - 4, COLORS[line - 1] | 0xFF000000);
            boolean lit = System.currentTimeMillis() - flash[line - 1] < 120;
            if (lit) g.fill(hitX - 10, y - 8, hitX + 10, y + 9, 0x66FFFFFF);
        }
        // barra de acierto
        g.fill(hitX - 1, top - 14, hitX + 2, top + 3 * GAP + 14, 0xFF7A1F1F);

        // notas
        for (int i = 0; i < notes.size(); i++) {
            if (hit[i]) continue;
            Song.Note n = notes.get(i);
            double x = hitX + (song.noteTimeMs(n) - t) * song.speed;
            if (x < px + 30 || x > px + PW - 8) continue;
            int y = top + (4 - n.line()) * GAP;
            boolean missed = resolved[i];
            int color = missed ? 0xFF8A8A8A : COLORS[n.line() - 1];
            ellipse(g, (int) x, y, 6, 4, 0xFF1E1624);
            ellipse(g, (int) x, y, 5, 3, color);
            g.fill((int) x + 5, y - 16, (int) x + 7, y, 0xFF1E1624);
        }

        // estadísticas
        int max = Song.maxMisses(notes.size());
        g.drawCenteredString(font, Component.translatable("screen.arcansymphony.stats", hits, notes.size(), misses, max),
                width / 2, py + PH + 8, 0xFFFFFFFF);
        if (finished) {
            g.drawCenteredString(font, Component.translatable(success ? "screen.arcansymphony.done" : "screen.arcansymphony.fail"),
                    width / 2, py + PH + 22, success ? 0xFF8CFF9C : 0xFFFF7A7A);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private static void ellipse(GuiGraphics g, int cx, int cy, int rx, int ry, int color) {
        for (int dy = -ry; dy <= ry; dy++) {
            double f = 1.0 - (double) (dy * dy) / (ry * ry);
            int half = (int) Math.round(rx * Math.sqrt(Math.max(0, f)));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }
}
