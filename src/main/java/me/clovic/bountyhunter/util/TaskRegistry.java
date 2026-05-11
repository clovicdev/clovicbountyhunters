package me.clovic.bountyhunter.util;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.scheduler.BukkitTask;

public final class TaskRegistry {
    private final Set<BukkitTask> tasks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public BukkitTask track(BukkitTask task) {
        tasks.add(task);
        return task;
    }

    public void cancelAll() {
        for (BukkitTask task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }
}
