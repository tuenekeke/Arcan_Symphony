package com.arcansymphony.symphony;

import com.arcansymphony.ArcanSymphony;
import com.arcansymphony.item.FluteItem;
import com.arcansymphony.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * El servidor elige la sinfonía y la semilla de las notas, y luego comprueba el resultado:
 * tiene que haber pasado el tiempo que dura la canción y los aciertos no pueden superar las notas.
 */
@Mod.EventBusSubscriber(modid = ArcanSymphony.ID)
public final class SymphonyServer {
    private record Session(Song song, long seed, long startTick) {}

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final int COOLDOWN_START = 60, COOLDOWN_FAIL = 100, COOLDOWN_SUCCESS = 600, COOLDOWN_DRAWN = 40;

    /** Clic derecho con la flauta: sale una sinfonía al azar. */
    public static void start(ServerPlayer player) {
        Song song = Song.values()[player.getRandom().nextInt(Song.values().length)];
        long seed = player.getRandom().nextLong();
        SESSIONS.put(player.getUUID(), new Session(song, seed, player.level().getGameTime()));
        player.getCooldowns().addCooldown(ArcanSymphony.IVORY_FLUTE.get(), COOLDOWN_START);
        Net.sendTo(player, new Net.OpenFlute(song.ordinal(), seed));
    }

    /** Con la flauta en la mano: dibujar una nota lanza un hechizo pequeño (las sinfonías son mucho más fuertes). */
    public static void cast(ServerPlayer player, Net.Cast msg) {
        var flute = ArcanSymphony.IVORY_FLUTE.get();
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(flute)) return;
        if (SESSIONS.containsKey(player.getUUID())) return;
        if (msg.points().size() < 8 || com.arcansymphony.spell.Gesture.length(msg.points()) < 6) return;

        NoteSpell best = null;
        float bestScore = 0;
        for (NoteSpell n : NoteSpell.values()) {
            float score = n.gesture.score(msg.points());
            if (score > bestScore) { bestScore = score; best = n; }
        }
        if (best == null || bestScore < com.arcansymphony.spell.Gesture.WEAK) {
            player.getCooldowns().addCooldown(flute, 20);
            player.displayClientMessage(Component.translatable("msg.arcansymphony.note_fizzle"), true);
            return;
        }
        boolean full = bestScore >= com.arcansymphony.spell.Gesture.GOOD;
        player.getCooldowns().addCooldown(flute, COOLDOWN_DRAWN);
        player.displayClientMessage(Component.translatable("msg.arcansymphony.cast",
                Component.translatable(best.key())), true);
        NoteSpells.run(player, best, com.arcansymphony.spell.SpellCaster.aimDir(player, msg), full ? 1f : 0.5f);
    }

    /** El cliente avisa de cuántas notas ha acertado (negativo si se ha desafinado). */
    public static void finish(ServerPlayer player, int hits) {
        Session s = SESSIONS.remove(player.getUUID());
        if (s == null || !(player.getMainHandItem().getItem() instanceof FluteItem)) return;

        List<Song.Note> notes = s.song().generate(s.seed());
        long lastNoteMs = s.song().noteTimeMs(notes.get(notes.size() - 1));
        long elapsedMs = (player.level().getGameTime() - s.startTick()) * 50;
        if (elapsedMs < lastNoteMs - 400) return; // no ha dado tiempo a tocarla entera

        int total = notes.size();
        int need = total - Song.maxMisses(total);
        if (hits < need || hits > total) {
            player.getCooldowns().addCooldown(ArcanSymphony.IVORY_FLUTE.get(), COOLDOWN_FAIL);
            player.displayClientMessage(Component.translatable("msg.arcansymphony.song_fail"), true);
            return;
        }
        player.getCooldowns().addCooldown(ArcanSymphony.IVORY_FLUTE.get(), COOLDOWN_SUCCESS);
        float accuracy = (float) hits / total;
        player.displayClientMessage(Component.translatable("msg.arcansymphony.song_ok",
                Component.translatable(s.song().key())), true);
        Abilities.run(player, s.song(), 0.6f + 0.4f * accuracy);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }
}
