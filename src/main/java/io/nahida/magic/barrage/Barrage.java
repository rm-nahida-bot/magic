package io.nahida.magic.barrage;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

/**
 * 弹幕抽象（参考 UsefulMagic Barrage 抽象）
 */
public abstract class Barrage {
    protected Location origin;
    protected Vector direction;
    protected double speed;
    protected double damage;
    protected Entity shooter;
    protected String spellId;
    protected int lifeTicks;
    protected int age = 0;

    public Barrage(Location origin, Vector direction, double speed, double damage, Entity shooter, String spellId, int lifeTicks) {
        this.origin = origin;
        this.direction = direction.normalize();
        this.speed = speed;
        this.damage = damage;
        this.shooter = shooter;
        this.spellId = spellId;
        this.lifeTicks = lifeTicks;
    }

    public abstract void spawn();
    public abstract void tick();
    public abstract void onHit(Entity hit);
    public abstract boolean isDead();

    public int getAge() { return age; }
    public void incrementAge() { age++; }
    public boolean expired() { return age >= lifeTicks; }
}
