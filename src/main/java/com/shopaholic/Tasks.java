package com.shopaholic;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.server.MinecraftServer;

/** Простой планировщик: выполнить действие через N тиков сервера. */
public final class Tasks {
    private Tasks() {}

    private record Task(long at, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();

    public static void later(MinecraftServer server, int ticks, Runnable run) {
        TASKS.add(new Task(server.getTickCount() + ticks, run));
    }

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) return;
        long now = server.getTickCount();
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext();) {
            Task t = it.next();
            if (t.at() <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Exception e) {
                ShopaholicMod.LOGGER.error("Shopaholic task failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
    }
}
