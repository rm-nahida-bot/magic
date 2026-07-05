package io.nahida.magic.formation.impl;

import io.nahida.magic.formation.Formation;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class DefendFormation extends Formation {
    public DefendFormation(UUID owner, Location core, List<Location> crystals) {
        super(owner, core, crystals);
    }
    @Override public String id() { return "defend"; }
    @Override public String displayName() { return "§b✦ 防御阵"; }
    @Override public int manaCostPerTick() { return 2; }
    @Override public double radius() { return 8; }

    @Override public void onActivate(Player owner) {
        owner.sendMessage("§b✦ 防御阵激活（半径 " + (int) radius() + "m）");
    }

    @Override public void onDeactivate(Player owner) {
        owner.sendMessage("§7✦ 防御阵失效");
    }

    @Override
    public void tick(Player owner) {
        // 给范围内友方加吸收 +2
        for (var e : core.getWorld().getNearbyEntities(core, radius(), radius(), radius())) {
            if (e instanceof Player p && !p.getUniqueId().equals(this.owner)) continue;
            if (e instanceof org.bukkit.entity.LivingEntity le) {
                double abs = le.getAbsorptionAmount();
                le.setAbsorptionAmount(Math.min(20, abs + 0.2));
            }
        }
        // 粒子效果
        if (age % 4 == 0) {
            for (Location loc : crystals) {
                loc.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc.clone().add(0.5, 1, 0.5), 2);
            }
        }
    }
}
