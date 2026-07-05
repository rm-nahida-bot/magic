package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.Particle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.scheduler.BukkitRunnable;

public class AntiEntityDomainSpell extends AbstractSpell {
    @Override public String id() { return "anti_entity_domain"; }
    @Override public String displayName() { return "反实体领域"; }
    @Override public int level() { return 4; }
    @Override public double baseCost() { return 70; }
    @Override public double baseDamage() { return 3; }
    @Override public int usageTicks() { return 80; }
    @Override public int cooldownTicks() { return 180; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location center = player.getLocation();
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                // 修复 B4：玩家离线时取消（防止 NPE）
                if (!player.isOnline()) { cancel(); return; }
                if (t++ >= 100) { cancel(); return; }
                if (mana.getMana(player) < 1) { cancel(); return; }
                // B7 已修复，Math.ceil 后 0.2 -> 1，扣 1 点蓝
                mana.consume(player, 0.2);
                center.getWorld().spawnParticle(Particle.END_ROD, center.clone().add(
                    Math.cos(t * 0.3) * 5, 0.5, Math.sin(t * 0.3) * 5), 2);
                for (var e : center.getWorld().getNearbyEntities(center, 8, 8, 8)) {
                    // 修复 B11：用 UUID 比较（避免 equals 误判）
                    if (e instanceof org.bukkit.entity.LivingEntity le
                            && !e.getUniqueId().equals(player.getUniqueId())) {
                        svc().damage().damage(player, le, baseDamage() * 0.3, id());
                        le.setVelocity(le.getVelocity().multiply(0.8));
                    }
                }
            }
        }.runTaskTimer(MagicPlugin.getInstance(), 0L, 2L);
    }
}
