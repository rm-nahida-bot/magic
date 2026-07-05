package io.nahida.magic.barrage.impl;

import io.nahida.magic.barrage.Barrage;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

public class MeteoriteBarrage extends Barrage {
    private double gravity = 0.4;

    public MeteoriteBarrage(Location origin, Vector direction, double speed, double damage, Entity shooter, String spellId, int life) {
        super(origin, direction, speed, damage, shooter, spellId, life);
    }

    @Override public void spawn() {}

    @Override
    public void tick() {
        direction.setY(direction.getY() - gravity); // 重力
        origin.add(direction.clone().multiply(speed));
        origin.getWorld().spawnParticle(Particle.LAVA, origin, 3);
        if (origin.getBlock().getType().isSolid()) {
            onHit(null);
            return;
        }
        for (Entity e : origin.getWorld().getNearbyEntities(origin, 1.5, 1.5, 1.5)) {
            if (e.equals(shooter)) continue;
            if (e instanceof LivingEntity) {
                onHit(e);
                return;
            }
        }
    }

    @Override
    public void onHit(Entity hit) {
        origin.getWorld().createExplosion(origin, (float) damage, false, false);
        age = lifeTicks;
    }

    @Override public boolean isDead() { return age >= lifeTicks; }
}
