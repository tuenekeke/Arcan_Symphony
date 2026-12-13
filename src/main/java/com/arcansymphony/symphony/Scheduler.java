package com.arcansymphony.symphony;

import com.arcansymphony.ArcanSymphony;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Ejecuta acciones dentro de N ticks (para efectos que duran unos segundos). */
@Mod.EventBusSubscriber(modid = ArcanSymphony.ID)
public final class Scheduler {
    private static final class Task {
        int ticks;
        final Runnable action;
        Task(int ticks, Runnable action) { this.ticks = ticks; this.action = action; }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    public static void in(int ticks, Runnable action) { TASKS.add(new Task(ticks, action)); }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Task t : new ArrayList<>(TASKS)) {
            if (t.ticks-- <= 0) {
                TASKS.remove(t);
                t.action.run();
            }
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { TASKS.clear(); }
}
