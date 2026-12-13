package com.arcansymphony.spell;

import java.util.ArrayList;
import java.util.List;

/** Reconocedor de trazos. Java puro, sin Minecraft. Coordenadas con Y hacia abajo. */
public final class Gesture {
    private static final int N = 64;
    /** A partir de aquí el hechizo sale entero; entre WEAK y GOOD sale débil; por debajo falla. */
    public static final float GOOD = 0.72f;
    public static final float WEAK = 0.58f;

    private final boolean closed;
    private final List<float[][]> templates = new ArrayList<>();
    /** Distancia inicio-final dividida por el largo del trazo: 1 = recta, 0 = vuelve al punto de partida. */
    private float minChord = 0, maxChord = 1;

    /** 0 = cualquier orientación, 1 = horizontal, 2 = vertical; tilt = cuántos grados se tolera de desvío. */
    private int axis = 0;
    private float tilt = 0;

    private Gesture axis(int axis, float tiltDegrees) {
        this.axis = axis;
        this.tilt = tiltDegrees;
        return this;
    }

    /** Si es mayor que 0, el trazo tiene que acabar cerca de donde empezó (fracción del tamaño del dibujo). */
    private float requireClosed = 0;

    /** Si es mayor que 0, el trazo tiene que acabar LEJOS de donde empezó (una espiral no es un círculo). */
    private float requireOpen = 0;

    private Gesture requireOpen(float fraction) {
        this.requireOpen = fraction;
        return this;
    }

    private Gesture requireClosed(float fraction) {
        this.requireClosed = fraction;
        return this;
    }

    private Gesture chord(float min, float max) {
        this.minChord = min;
        this.maxChord = max;
        return this;
    }

    private Gesture(boolean closed, float[][]... variants) {
        this.closed = closed;
        for (float[][] v : variants) templates.add(v);
    }

    private static float[] p(float x, float y) { return new float[]{x, y}; }

    private static float[][] circle() {
        float[][] out = new float[65][];
        for (int i = 0; i <= 64; i++) {
            double t = Math.PI * 2 * i / 64; // empieza arriba y va en sentido horario
            out[i] = p((float) (.5 + .5 * Math.sin(t)), (float) (.5 - .5 * Math.cos(t)));
        }
        return out;
    }

    public static final Gesture CIRCLE = new Gesture(true, circle());
    /** Zigzag: Z, su espejo y un rayo inclinado. */
    public static final Gesture ZIGZAG = new Gesture(false,
            new float[][]{p(0, 0), p(1, 0), p(0, 1), p(1, 1)},
            new float[][]{p(1, 0), p(0, 0), p(1, 1), p(0, 1)},
            new float[][]{p(.65f, 0), p(.25f, .55f), p(.75f, .45f), p(.35f, 1)}).chord(0f, 0.7f);
    public static final Gesture VEE = new Gesture(false, new float[][]{p(0, 0), p(.5f, 1), p(1, 0)});
    /** Triángulo con la punta arriba; se puede empezar por cualquier vértice y en cualquier sentido. */
    public static final Gesture TRIANGLE = new Gesture(true, new float[][]{p(.5f, 0), p(1, .87f), p(0, .87f), p(.5f, 0)});
    /** Raya vertical, de arriba abajo o al revés. */
    public static final Gesture VLINE = new Gesture(false,
            new float[][]{p(.5f, 0), p(.5f, 1)}, new float[][]{p(.5f, 1), p(.5f, 0)}).chord(0.85f, 1f).axis(2, 24);
    /** Acento circunflejo (V al revés). */
    public static final Gesture CARET = new Gesture(false, new float[][]{p(0, 1), p(.5f, 0), p(1, 1)});
    /** Raya horizontal, de izquierda a derecha o al revés. */
    public static final Gesture LINE = new Gesture(false,
            new float[][]{p(0, .5f), p(1, .5f)}, new float[][]{p(1, .5f), p(0, .5f)}).chord(0.85f, 1f).axis(1, 24);

    /** Un punto: apenas mover la mirilla. Se reconoce por separado (ver SpellCaster). */
    public static final Gesture DOT = new Gesture(false, new float[][]{p(.5f, .5f), p(.5f, .5f)});
    /** Tajo: una raya en diagonal (/ o \\), en cualquier sentido. */
    public static final Gesture DIAG = new Gesture(false,
            new float[][]{p(0, 1), p(1, 0)}, new float[][]{p(1, 0), p(0, 1)},
            new float[][]{p(0, 0), p(1, 1)}, new float[][]{p(1, 1), p(0, 0)}).chord(0.85f, 1f).axis(3, 0);
    /** Estrella de cinco puntas de un solo trazo (pentagrama), cerrada. */
    public static final Gesture STAR = new Gesture(true, star()).requireClosed(0.38f);
    /** Espiral: de fuera hacia dentro o al revés, en los dos sentidos. */
    public static final Gesture SPIRAL = new Gesture(false, spiralVariants()).requireOpen(0.4f);

    private static float[][] star() {
        int[] order = {0, 2, 4, 1, 3, 0};
        float[][] out = new float[order.length][];
        for (int i = 0; i < order.length; i++) {
            double a = -Math.PI / 2 + Math.PI * 2 * order[i] / 5;
            out[i] = p((float) (.5 + .5 * Math.cos(a)), (float) (.5 + .5 * Math.sin(a)));
        }
        return out;
    }

    /** La espiral se puede empezar desde cualquier ángulo: 24 puntos de partida x 4 variantes. */
    private static float[][][] spiralVariants() {
        double[] turns = {1.25, 1.75, 2.25};
        float[][][] out = new float[24 * 4 * turns.length][][];
        int n = 0;
        for (double t : turns)
            for (int phase = 0; phase < 24; phase++)
                for (int v = 0; v < 4; v++) out[n++] = spiral(v < 2, v % 2 == 0, Math.PI * 2 * phase / 24, t);
        return out;
    }

    private static float[][] spiral(boolean inward, boolean clockwise, double phase, double turns) {
        int n = 72;
        float[][] out = new float[n + 1][];
        for (int i = 0; i <= n; i++) {
            double k = (double) i / n;
            double r = inward ? .5 * (1 - .85 * k) : .5 * (.15 + .85 * k);
            double a = phase + Math.PI * 2 * turns * k * (clockwise ? 1 : -1);
            out[i] = p((float) (.5 + r * Math.cos(a)), (float) (.5 + r * Math.sin(a)));
        }
        return out;
    }

    // ---- Formas de notas musicales (para la flauta)
    private static float[][] noteHead(boolean flag) {
        java.util.List<float[]> l = new ArrayList<>();
        if (flag) { l.add(p(.95f, .5f)); l.add(p(.75f, .22f)); }
        l.add(p(.55f, 0)); l.add(p(.55f, .8f));
        for (int i = 1; i <= 12; i++) {            // la cabeza de la nota: un óvalo a la izquierda del palo
            double t = Math.PI * 2 * i / 12;
            l.add(p((float) (.35 + .2 * Math.cos(t)), (float) (.8 + .2 * Math.sin(t))));
        }
        return l.toArray(new float[0][]);
    }
    /** Negra: palo hacia abajo y cabeza redonda. */
    public static final Gesture NOTE_QUARTER = new Gesture(false, noteHead(false));
    /** Corchea: lo mismo con un rabito arriba. */
    public static final Gesture NOTE_EIGHTH = new Gesture(false, noteHead(true));
    /** Dos notas unidas por una barra: un arco cuadrado (en cualquier sentido). */
    public static final Gesture NOTE_BEAM = new Gesture(false,
            new float[][]{p(0, .9f), p(0, .1f), p(1, .1f), p(1, .9f)},
            new float[][]{p(1, .9f), p(1, .1f), p(0, .1f), p(0, .9f)});
    /** Redonda: un óvalo vacío. */
    public static final Gesture NOTE_WHOLE = CIRCLE;

    /** Puntos de la forma para dibujarla como guía (primera variante). */
    public List<float[]> guide(int n) {
        List<float[]> pts = new ArrayList<>();
        if (this == DOT) {
            for (int i = 0; i < n; i++) pts.add(p(.5f, .5f));
            return pts;
        }
        for (float[] q : templates.get(0)) pts.add(q);
        return resample(pts, n);
    }

    /** Puntuación de 0 a 1 del trazo contra la forma (la mejor de sus variantes). */
    public float score(List<float[]> stroke) {
        if (this == DOT) return 0; // el punto se detecta aparte (trazo casi sin movimiento)
        if (stroke.size() < 2 || length(stroke) <= 0) return 0;
        if (!closed) {
            // Una raya tiene que ser recta y un zigzag no puede serlo
            float[] f = stroke.get(0), l = stroke.get(stroke.size() - 1);
            double chord = Math.hypot(f[0] - l[0], f[1] - l[1]) / length(stroke);
            if (chord < minChord || chord > maxChord) return 0;
            if (axis != 0) {
                double ang = Math.abs(Math.toDegrees(Math.atan2(l[1] - f[1], l[0] - f[0])));
                if (axis == 3) {
                    double fromHorizontal = Math.min(ang, 180 - ang);
                    if (fromHorizontal < 30 || fromHorizontal > 60) return 0; // la diagonal tiene que ser de verdad diagonal
                } else {
                    double dev = axis == 1 ? Math.min(ang, 180 - ang) : Math.abs(90 - ang);
                    if (dev > tilt) return 0; // una raya en diagonal no vale ni como horizontal ni como vertical
                }
            }
        }
        List<float[]> input = new ArrayList<>(stroke);
        if (requireOpen > 0) {
            float[] f = input.get(0), l = input.get(input.size() - 1);
            if (Math.hypot(f[0] - l[0], f[1] - l[1]) < requireOpen * extent(input)) return 0;
        }
        if (requireClosed > 0) {
            float[] f = input.get(0), l = input.get(input.size() - 1);
            if (Math.hypot(f[0] - l[0], f[1] - l[1]) > requireClosed * extent(input)) return 0;
        }
        if (closed) {
            // Un círculo casi cerrado cuenta como cerrado
            float[] a = input.get(0), b = input.get(input.size() - 1);
            if (Math.hypot(a[0] - b[0], a[1] - b[1]) < 0.4 * extent(input)) input.add(a);
        }
        List<float[]> a = normalize(resample(input, N));
        double best = Double.MAX_VALUE;
        for (float[][] tpl : templates) {
            List<float[]> t = new ArrayList<>();
            for (float[] q : tpl) t.add(q);
            List<float[]> b = normalize(resample(t, N));
            if (!closed) {
                best = Math.min(best, distance(a, b, 0, 1));
            } else {
                for (int shift = 0; shift < N; shift++) {
                    best = Math.min(best, distance(a, b, shift, 1));
                    best = Math.min(best, distance(a, b, shift, -1));
                }
            }
        }
        return (float) Math.max(0, 1 - best / 0.50);
    }

    private static double distance(List<float[]> a, List<float[]> b, int shift, int dir) {
        double sum = 0;
        for (int i = 0; i < N; i++) {
            float[] q = b.get(Math.floorMod(shift + dir * i, N));
            sum += Math.hypot(a.get(i)[0] - q[0], a.get(i)[1] - q[1]);
        }
        return sum / N;
    }

    public static double length(List<float[]> pts) {
        double len = 0;
        for (int i = 1; i < pts.size(); i++)
            len += Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]);
        return len;
    }

    private static float extent(List<float[]> pts) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float[] q : pts) {
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
            minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
        }
        return Math.max(maxX - minX, maxY - minY);
    }

    private static List<float[]> resample(List<float[]> pts, int n) {
        double step = length(pts) / (n - 1), acc = 0;
        List<float[]> out = new ArrayList<>();
        float[] prev = pts.get(0);
        out.add(prev);
        for (int i = 1; i < pts.size() && out.size() < n; i++) {
            float[] cur = pts.get(i);
            double d = Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
            while (d > 0 && acc + d >= step && out.size() < n) {
                double k = (step - acc) / d;
                prev = new float[]{(float) (prev[0] + k * (cur[0] - prev[0])), (float) (prev[1] + k * (cur[1] - prev[1]))};
                out.add(prev);
                d = Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
                acc = 0;
            }
            acc += d;
            prev = cur;
        }
        while (out.size() < n) out.add(pts.get(pts.size() - 1));
        return out;
    }

    /** Centra y escala igual en X e Y, así una línea sigue siendo línea. */
    private static List<float[]> normalize(List<float[]> pts) {
        float scale = Math.max(extent(pts), 1e-4f);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float[] q : pts) {
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
            minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
        }
        float cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        List<float[]> out = new ArrayList<>(pts.size());
        for (float[] q : pts) out.add(new float[]{(q[0] - cx) / scale, (q[1] - cy) / scale});
        return out;
    }
}
