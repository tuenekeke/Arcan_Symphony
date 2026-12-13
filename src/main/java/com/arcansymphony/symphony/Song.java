package com.arcansymphony.symphony;

import com.arcansymphony.spell.Gesture;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Las sinfonías. Cada una tiene su ritmo, su número de notas y su habilidad (ver Abilities).
 * Las notas se generan al azar a partir de una semilla que elige el servidor, así cliente y
 * servidor conocen exactamente la misma canción.
 */
public enum Song {
    STORM("storm", Gesture.NOTE_EIGHTH, 0xFF9FD8FF, 1000, 0.085f, 7, 1, 1, 1, 2, 0.5),
    DAWN("dawn", Gesture.NOTE_WHOLE, 0xFFFFE066, 1100, 0.07f, 6, 1, 2, 1, 1),
    SKY("sky", Gesture.NOTE_BEAM, 0xFF9BFFB0, 1000, 0.09f, 8, 1, 1, 0.5, 1, 2),
    TITAN("titan", Gesture.NOTE_QUARTER, 0xFFFF9A3C, 900, 0.10f, 9, 0.5, 1, 1, 0.5, 1);

    /** Tiempo de cortesía antes de la primera nota, en milisegundos. */
    public static final long LEAD_MS = 2500;

    /** Nota: instante en pulsos y línea del pentagrama (1 = la de abajo, 4 = la de arriba). */
    public record Note(double beat, int line) {}

    public final String id;
    /** Nota que se dibuja con la flauta para lanzar esta sinfonía directamente. */
    public final Gesture gesture;
    public final int color;
    public final int tempoMs;
    /** Velocidad a la que viajan las notas en pantalla, en píxeles por milisegundo. */
    public final float speed;
    public final int count;
    private final double[] gaps;

    Song(String id, Gesture gesture, int color, int tempoMs, float speed, int count, double... gaps) {
        this.id = id;
        this.gesture = gesture;
        this.color = color;
        this.tempoMs = tempoMs;
        this.speed = speed;
        this.count = count;
        this.gaps = gaps;
    }

    public String key() { return "song.arcansymphony." + id; }
    public String descKey() { return "song.arcansymphony." + id + ".desc"; }

    public static Song byId(int index) { return values()[Math.floorMod(index, values().length)]; }

    public long noteTimeMs(Note n) { return LEAD_MS + Math.round(n.beat() * tempoMs); }

    public List<Note> generate(long seed) {
        Random r = new Random(seed * 31L + ordinal());
        List<Note> out = new ArrayList<>();
        double beat = 0;
        int last = 0;
        for (int i = 0; i < count; i++) {
            if (i > 0) beat += gaps[r.nextInt(gaps.length)];
            int line = 1 + r.nextInt(4);
            if (line == last && r.nextInt(100) < 65) line = line % 4 + 1; // evita repetir tanto la misma línea
            last = line;
            out.add(new Note(beat, line));
        }
        return out;
    }

    /** Fallos permitidos antes de que la melodía se desafine. */
    public static int maxMisses(int total) { return Math.max(2, total / 4); }
}
