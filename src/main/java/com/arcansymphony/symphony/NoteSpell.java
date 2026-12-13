package com.arcansymphony.symphony;

import com.arcansymphony.spell.Gesture;

/**
 * Notas que se DIBUJAN con la flauta (clic izquierdo mantenido). Son hechizos pequeños y distintos
 * de las sinfonías: las sinfonías, que se tocan en el pentagrama, son mucho más poderosas.
 */
public enum NoteSpell {
    QUARTER("quarter", Gesture.NOTE_QUARTER, 0xFFFF9A3C),
    EIGHTH("eighth", Gesture.NOTE_EIGHTH, 0xFF9FD8FF),
    BEAM("beam", Gesture.NOTE_BEAM, 0xFF9BFFB0),
    WHOLE("whole", Gesture.NOTE_WHOLE, 0xFFFFE066);

    public final String id;
    public final Gesture gesture;
    public final int color;

    NoteSpell(String id, Gesture gesture, int color) {
        this.id = id;
        this.gesture = gesture;
        this.color = color;
    }

    public String key() { return "note.arcansymphony." + id; }
    public String descKey() { return "note.arcansymphony." + id + ".desc"; }
}
