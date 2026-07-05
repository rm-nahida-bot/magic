package io.nahida.magic.formation.impl;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.formation.Formation;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class SwordAttackFormation extends Formation {
    public SwordAttackFormation(UUID owner, Location core, List<Location> crystals) {
        super(owner, core, crystals);
    }
    @Override public String id() { return "sword_attack"; }
    @Override public String displayName() { return "§c✦ 剑阵"; }
    @Override public int manaCostPerTick() { return 5; }
    @Override public double radius() { return 12; }

    @Override public void onActivate(Player owner) {
        owner.sendMessage("§c✦ 剑阵激活");
    }
    @Override public void onDeactivate(Player owner) {
        owner.sendMessage("§7✦ 剑阵失效");
    }

    @Override
    public void tick(Player owner) {
        // 每 10 tick 对范围内敌人造成伤害
        if (age % 10 == 0) {
            for (var e : core.getWorld().getNearbyEntities(core, radius(), radius(), radius())) {
                if (e instanceof org.bukkit.entity.LivingEntity le && !(e instanceof Player p && p.getUniqueId().equals(this.owner))) {
                    MagicPlugin.getInstance().getDamageHandler().damage(owner, le, 4, id());
                }
            }
        }
        // 剑气粒子
        for (Location loc : crystals) {
            loc.getWorld().spawnParticle(Particle.SWEEP_ATTACK, loc.clone().add(0.5, 1, 0.5), 1);
        }
    }
}
