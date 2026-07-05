package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.barrage.impl.StraightBarrage;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class StarrySpell extends AbstractSpell {
    @Override public String id() { return "starry"; }
    @Override public String displayName() { return "星空"; }
    @Override public int level() { return 4; }
    @Override public double baseCost() { return 60; }
    @Override public double baseDamage() { return 8; }
    @Override public int usageTicks() { return 80; }
    @Override public int cooldownTicks() { return 160; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        // 8 道星光环绕
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                // 修复 B5：玩家离线时取消（防止 NPE）
                if (!player.isOnline()) { cancel(); return; }
                if (t++ >= 60) { cancel(); return; }
                for (int i = 0; i < 8; i++) {
                    double angle = Math.toRadians(45 * i + t * 10);
                    Vector spread = dir.clone().rotateAroundAxis(new Vector(0, 1, 0), angle);
                    Location spawn = eye.clone().add(spread.clone().multiply(3));
                    spawn.getWorld().spawnParticle(Particle.END_ROD, spawn, 3);
                    for (var e : spawn.getWorld().getNearbyEntities(spawn, 1, 1, 1)) {
                        if (e instanceof org.bukkit.entity.LivingEntity le && !e.equals(player)) {
                            svc().damage().damage(player, le, baseDamage() * 0.2, id());
                        }
                    }
                }
            }
        }.runTaskTimer(MagicPlugin.getInstance(), 0L, 1L);
    }
}
