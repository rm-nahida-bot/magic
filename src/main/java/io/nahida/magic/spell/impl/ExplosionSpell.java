package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.scheduler.BukkitRunnable;

public class ExplosionSpell extends AbstractSpell {
    @Override public String id() { return "explosion"; }
    @Override public String displayName() { return "爆破"; }
    @Override public int level() { return 5; }
    @Override public double baseCost() { return 150; }
    @Override public double baseDamage() { return 30; }
    @Override public int usageTicks() { return 120; }
    @Override public int cooldownTicks() { return 240; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location target = player.getTargetBlockExact(30).getLocation();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                if (t++ >= 20) {
                    cancel();
                    target.getWorld().createExplosion(target, (float) baseDamage(), false, false);
                    for (var e : target.getWorld().getNearbyEntities(target, 6, 6, 6)) {
                        if (e instanceof org.bukkit.entity.LivingEntity le && !e.equals(player)) {
                            svc().damage().damage(player, le, baseDamage() * 0.7, id());
                        }
                    }
                    return;
                }
                target.getWorld().spawnParticle(Particle.SMOKE, target.clone().add(0, 1, 0), 50, 1, 1, 1, 0.05);
            }
        }.runTaskTimer(MagicPlugin.getInstance(), 0L, 1L);
    }
}
