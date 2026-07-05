package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.scheduler.BukkitRunnable;

public class SwordFormationSpell extends AbstractSpell {
    @Override public String id() { return "sword_formation"; }
    @Override public String displayName() { return "剑阵"; }
    @Override public int level() { return 3; }
    @Override public double baseCost() { return 50; }
    @Override public double baseDamage() { return 6; }
    @Override public int usageTicks() { return 60; }
    @Override public int cooldownTicks() { return 120; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location center = player.getLocation().add(player.getLocation().getDirection().multiply(5));
        // 修复 B10：剑阵改为 60 tick 持续（每 5 tick 一次伤害判定 + 持续粒子）
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (!player.isOnline()) { cancel(); return; }
                if (t++ >= 60) { cancel(); return; }
                // 每 tick 绘粒子
                for (int i = 0; i < 6; i++) {
                    double angle = Math.toRadians(60 * i + t * 6);
                    double x = Math.cos(angle) * 4;
                    double z = Math.sin(angle) * 4;
                    Location swordLoc = center.clone().add(x, 1, z);
                    player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, swordLoc, 1, 0, 0, 0, 0);
                }
                // 每 5 tick 判定一次伤害
                if (t % 5 == 0) {
                    for (int i = 0; i < 6; i++) {
                        double angle = Math.toRadians(60 * i);
                        double x = Math.cos(angle) * 4;
                        double z = Math.sin(angle) * 4;
                        Location swordLoc = center.clone().add(x, 1, z);
                        for (var e : swordLoc.getWorld().getNearbyEntities(swordLoc, 1.5, 1.5, 1.5)) {
                            if (e instanceof org.bukkit.entity.LivingEntity le && !e.getUniqueId().equals(player.getUniqueId())) {
                                svc().damage().damage(player, le, baseDamage(), id());
                            }
                        }
                    }
                }
            }
        }.runTaskTimer(MagicPlugin.getInstance(), 0L, 1L);
    }
}
