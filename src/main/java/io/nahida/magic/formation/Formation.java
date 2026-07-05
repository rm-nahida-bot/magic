package io.nahida.magic.formation;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * 阵法抽象（参考 UsefulMagic FormationCrystalStyle）
 */
public abstract class Formation {
    protected final UUID owner;
    protected final Location core;
    protected final List<Location> crystals;
    protected boolean active = false;
    protected int age = 0;

    public Formation(UUID owner, Location core, List<Location> crystals) {
        this.owner = owner;
        this.core = core;
        this.crystals = crystals;
    }

    public abstract String id();
    public abstract String displayName();
    public abstract int manaCostPerTick();
    public abstract double radius();
    public abstract void tick(Player owner);   // 每 2 tick 调用一次
    public abstract void onActivate(Player owner);
    public abstract void onDeactivate(Player owner);

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Location getCore() { return core; }
    public UUID getOwner() { return owner; }
    public List<Location> getCrystals() { return crystals; }
    public int getAge() { return age; }
    public void incrementAge() { age++; }
    public boolean expired() { return age > 20 * 60 * 5; } // 5 分钟超时
}
