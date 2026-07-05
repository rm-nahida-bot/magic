package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.barrage.impl.MeteoriteBarrage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;

public class MeteoriteSpell extends AbstractSpell {
    @Override public String id() { return "meteorite"; }
    @Override public String displayName() { return "陨石"; }
    @Override public int level() { return 4; }
    @Override public double baseCost() { return 80; }
    @Override public double baseDamage() { return 25; }
    @Override public int usageTicks() { return 100; }
    @Override public int cooldownTicks() { return 200; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location target = player.getTargetBlockExact(60).getLocation();
        Location spawn = target.clone().add(0, 30, 0);
        Vector dir = target.toVector().subtract(spawn.toVector()).normalize();
        svc().barrage().spawn(
            new MeteoriteBarrage(spawn, dir, 0.6, baseDamage(), player, id(), 100)
        );
    }
}
