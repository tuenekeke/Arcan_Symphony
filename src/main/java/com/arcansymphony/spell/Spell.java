package com.arcansymphony.spell;

public enum Spell {
    LIGHT("light", Gesture.CIRCLE, 0xFFFFE066),
    BOLT("bolt", Gesture.ZIGZAG, 0xFF9FD8FF),
    PUSH("push", Gesture.VEE, 0xFFD6B3FF),
    SHIELD("shield", Gesture.TRIANGLE, 0xFF7FB2FF),
    FIRE("fire", Gesture.LINE, 0xFFFF9A3C),
    ASCENT("ascent", Gesture.VLINE, 0xFF9BFFB0),
    HEAL("heal", Gesture.CARET, 0xFFFF8FB5),
    DOT("dot", Gesture.DOT, 0xFFFFFFFF),
    SLASH("slash", Gesture.DIAG, 0xFFB8F0FF),
    STAR("star", Gesture.STAR, 0xFFFFE9A0),
    SPIRAL("spiral", Gesture.SPIRAL, 0xFFC08CFF);

    public final String id;
    public final Gesture gesture;
    public final int color;

    Spell(String id, Gesture gesture, int color) {
        this.id = id;
        this.gesture = gesture;
        this.color = color;
    }

    public String key() { return "spell.arcansymphony." + id; }
    public String descKey() { return "spell.arcansymphony." + id + ".desc"; }
}
