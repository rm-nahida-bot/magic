package io.nahida.magic.formation;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.formation.impl.DefendFormation;
import io.nahida.magic.formation.impl.EnergyFormation;
import io.nahida.magic.formation.impl.RecoverFormation;
import io.nahida.magic.formation.impl.SwordAttackFormation;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 阵法管理：扫描核心周围的水晶 → 创建 Formation → tick 推进
 *
 * 最简实现：
 * - 核心：玩家手持"法杖"右键 末影水晶 形成
 * - 水晶：周围 5 格内的 end_crystal（最多 4 个）
 * - 阵法类型：基于核心方块类型（能量/钻石/绿宝石/红石/铁块）
 */
public class FormationManager {
    private final MagicPlugin plugin;
    private final CopyOnWriteArrayList<Formation> activeFormations = new CopyOnWriteArrayList<>();
    private BukkitTask task;

    public FormationManager(MagicPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (task != null) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Iterator<Formation> it = activeFormations.iterator();
            while (it.hasNext()) {
                Formation f = it.next();
                f.incrementAge();
                Player owner = Bukkit.getPlayer(f.getOwner());
                if (owner == null || !owner.isOnline() || f.expired() || !coreStillExists(f)) {
                    if (owner != null) f.onDeactivate(owner);
                    it.remove();
                    continue;
                }
                // 检查 mana
                var mana = plugin.getManaManager();
                int cost = f.manaCostPerTick();
                if (mana.getMana(owner) < cost) {
                    owner.sendMessage(f.displayName() + " §c法力耗尽，阵法失效");
                    f.onDeactivate(owner);
                    it.remove();
                    continue;
                }
                mana.consume(owner, cost);
                f.tick(owner);
            }
        }, 20L, 2L); // 每 2 tick
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        activeFormations.clear();
    }

    /**
     * 玩家尝试激活阵法
     * @param player 玩家
     * @param core 核心位置
     * @return 是否成功
     */
    public boolean tryActivate(Player player, Location core) {
        // 找周围的水晶（最多 4 个，5 格内）
        List<Location> crystals = new ArrayList<>();
        for (var e : core.getWorld().getNearbyEntities(core, 5, 5, 5)) {
            if (e instanceof org.bukkit.entity.EnderCrystal ec && crystals.size() < 4) {
                crystals.add(ec.getLocation());
            }
        }
        if (crystals.size() < 1) {
            player.sendMessage("§c阵法至少需要 1 个末影水晶");
            return false;
        }

        // 根据核心方块类型选择阵法
        Formation formation;
        Material type = core.getBlock().getType();
        formation = switch (type) {
            case IRON_BLOCK -> new DefendFormation(player.getUniqueId(), core, crystals);
            case DIAMOND_BLOCK -> new RecoverFormation(player.getUniqueId(), core, crystals);
            case EMERALD_BLOCK -> new EnergyFormation(player.getUniqueId(), core, crystals);
            case REDSTONE_BLOCK -> new SwordAttackFormation(player.getUniqueId(), core, crystals);
            default -> null;
        };
        if (formation == null) {
            player.sendMessage("§c核心必须是铁/钻石/绿宝石/红石方块之一");
            return false;
        }

        // 检查同名阵法（一个玩家只能有一个）
        activeFormations.removeIf(f -> f.getOwner().equals(player.getUniqueId()));
        formation.setActive(true);
        formation.onActivate(player);
        activeFormations.add(formation);
        return true;
    }

    private boolean coreStillExists(Formation f) {
        return f.getCore().getBlock().getType().isSolid();
    }

    public List<Formation> getActiveFormations() {
        return activeFormations;
    }
}
