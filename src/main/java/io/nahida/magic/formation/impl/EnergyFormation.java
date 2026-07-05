package io.nahida.magic.formation.impl;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.formation.Formation;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class EnergyFormation extends Formation {
    public EnergyFormation(UUID owner, Location core, List<Location> crystals) {
        super(owner, core, crystals);
    }
    @Override public String id() { return "energy"; }
    @Override public String displayName() { return "§e✦ 能量阵"; }
    @Override public int manaCostPerTick() { return 3; }
    @Override public double radius() { return 6; }

    @Override public void onActivate(Player owner) {
        owner.sendMessage("§e✦ 能量阵激活（法力回复 +2/t）");
    }
    @Override public void onDeactivate(Player owner) {
        owner.sendMessage("§7✦ 能量阵失效");
    }

    @Override
    public void tick(Player owner) {
        // 给范围内的玩家 +2 mana/tick
        var mana = MagicPlugin.getInstance().getManaManager();
        for (var e : core.getWorld().getNearbyEntities(core, radius(), radius(), radius())) {
            if (e instanceof Player p && p.getUniqueId().equals(this.owner)) {
                mana.regen(p, 2);
            }
        }
        // 粒子
        for (Location loc : crystals) {
            loc.getWorld().spawnParticle(Particle.END_ROD, loc.clone().add(0.5, 1.5, 0.5), 2);
        }
    }
}
