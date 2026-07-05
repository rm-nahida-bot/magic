package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.barrage.impl.StraightBarrage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;

public class LightBeamSpell extends AbstractSpell {
    @Override public String id() { return "light_beam"; }
    @Override public String displayName() { return "光束"; }
    @Override public int level() { return 3; }
    @Override public double baseCost() { return 25; }
    @Override public double baseDamage() { return 12; }
    @Override public int usageTicks() { return 30; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        svc().barrage().spawn(
            new StraightBarrage(eye.clone().add(dir.clone().multiply(1.5)), dir, 2.5, baseDamage(), player, id(), 40)
        );
    }
}
