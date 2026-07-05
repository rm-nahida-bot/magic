package io.nahida.magic.barrage.impl;

import io.nahida.magic.barrage.Barrage;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

public class StraightBarrage extends Barrage {
    public StraightBarrage(Location origin, Vector direction, double speed, double damage, Entity shooter, String spellId, int life) {
        super(origin, direction, speed, damage, shooter, spellId, life);
    }

    @Override public void spawn() {}

    @Override
    public void tick() {
        origin.add(direction.clone().multiply(speed));
        origin.getWorld().spawnParticle(Particle.END_ROD, origin, 2, 0, 0, 0, 0.02);
        for (Entity e : origin.getWorld().getNearbyEntities(origin, 0.5, 0.5, 0.5)) {
            if (e.equals(shooter)) continue;
            if (e instanceof LivingEntity) {
                onHit(e);
                return;
            }
        }
    }

    @Override
    public void onHit(Entity hit) {
        if (shooter instanceof org.bukkit.entity.Player p) {
            io.nahida.magic.MagicPlugin.getInstance().getDamageHandler().damage(p, hit, damage, spellId);
        }
        origin.getWorld().spawnParticle(Particle.EXPLOSION, origin, 5);
        age = lifeTicks;
    }

    @Override
    public boolean isDead() {
        return age >= lifeTicks;
    }
}
