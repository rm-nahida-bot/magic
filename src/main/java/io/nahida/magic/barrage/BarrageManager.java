package io.nahida.magic.barrage;

import io.nahida.magic.MagicPlugin;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 弹幕调度器（每 tick 推进所有弹幕）
 */
public class BarrageManager {
    private final MagicPlugin plugin;
    private final CopyOnWriteArrayList<Barrage> barrages = new CopyOnWriteArrayList<>();
    private BukkitTask task;

    public BarrageManager(MagicPlugin plugin) {
        this.plugin = plugin;
    }

    public void spawn(Barrage b) {
        b.spawn();
        barrages.add(b);
    }

    public void start() {
        if (task != null) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Iterator<Barrage> it = barrages.iterator();
            while (it.hasNext()) {
                Barrage b = it.next();
                b.incrementAge();
                b.tick();
                if (b.expired() || b.isDead()) {
                    it.remove();
                }
            }
        }, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        barrages.clear();
    }

    public int count() { return barrages.size(); }
}
