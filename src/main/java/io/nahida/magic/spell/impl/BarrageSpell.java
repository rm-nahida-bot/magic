package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.barrage.impl.StraightBarrage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;

public class BarrageSpell extends AbstractSpell {
    @Override public String id() { return "barrage"; }
    @Override public String displayName() { return "弹幕"; }
    @Override public int level() { return 2; }
    @Override public double baseCost() { return 20; }
    @Override public double baseDamage() { return 5; }
    @Override public int usageTicks() { return 40; }
    @Override public int cooldownTicks() { return 60; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) {
            player.sendMessage("§c法力不足");
            return;
        }
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        // 3 波弹幕
        for (int w = 0; w < 3; w++) {
            for (int i = -1; i <= 1; i++) {
                Vector spread = dir.clone().rotateAroundY(Math.toRadians(i * 15));
                svc().barrage().spawn(
                    new StraightBarrage(eye.clone().add(spread.clone().multiply(1.5)),
                        spread, 0.8, baseDamage() * 0.6, player, id(), 80)
                );
            }
        }
    }
}
