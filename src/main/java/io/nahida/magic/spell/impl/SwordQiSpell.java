package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.barrage.impl.StraightBarrage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

public class SwordQiSpell extends AbstractSpell {
    @Override public String id() { return "sword_qi"; }
    @Override public String displayName() { return "剑气"; }
    @Override public int level() { return 1; }
    @Override public double baseCost() { return 15; }
    @Override public double baseDamage() { return 8; }
    @Override public int usageTicks() { return 30; }
    @Override public int cooldownTicks() { return 40; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) {
            player.sendMessage("§c法力不足");
            return;
        }
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        // 5 束扇形剑气
        for (int i = -2; i <= 2; i++) {
            Vector spread = dir.clone().rotateAroundY(Math.toRadians(i * 8));
            svc().barrage().spawn(
                new StraightBarrage(eye.clone().add(dir.clone().multiply(1.5)),
                    spread, 1.2, baseDamage(), player, id(), 60)
            );
        }
    }
}
