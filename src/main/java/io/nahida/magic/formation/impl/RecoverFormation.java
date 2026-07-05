package io.nahida.magic.formation.impl;

import io.nahida.magic.formation.Formation;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class RecoverFormation extends Formation {
    public RecoverFormation(UUID owner, Location core, List<Location> crystals) {
        super(owner, core, crystals);
    }
    @Override public String id() { return "recover"; }
    @Override public String displayName() { return "§a✦ 恢复阵"; }
    @Override public int manaCostPerTick() { return 1; }
    @Override public double radius() { return 8; }

    @Override public void onActivate(Player owner) {
        owner.sendMessage("§a✦ 恢复阵激活");
    }
    @Override public void onDeactivate(Player owner) {
        owner.sendMessage("§7✦ 恢复阵失效");
    }

    @Override
    public void tick(Player owner) {
        for (var e : core.getWorld().getNearbyEntities(core, radius(), radius(), radius())) {
            if (e instanceof org.bukkit.entity.LivingEntity le && !(e instanceof Player p && !p.getUniqueId().equals(this.owner))) {
                double max = le instanceof Player pl ? pl.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue() : 20;
                if (le.getHealth() < max) {
                    le.setHealth(Math.min(max, le.getHealth() + 0.3));
                }
            }
        }
        if (age % 4 == 0) {
            for (Location loc : crystals) {
                loc.getWorld().spawnParticle(Particle.HEART, loc.clone().add(0.5, 1, 0.5), 1);
            }
        }
    }
}
