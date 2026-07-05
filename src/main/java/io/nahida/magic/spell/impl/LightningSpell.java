package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

public class LightningSpell extends AbstractSpell {
    @Override public String id() { return "lightning"; }
    @Override public String displayName() { return "闪电"; }
    @Override public int level() { return 3; }
    @Override public double baseCost() { return 40; }
    @Override public double baseDamage() { return 15; }
    @Override public int usageTicks() { return 60; }
    @Override public int cooldownTicks() { return 100; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        Location target = player.getTargetBlockExact(40).getLocation().add(0, 5, 0);
        target.getWorld().strikeLightning(target);
        for (var e : target.getWorld().getNearbyEntities(target, 5, 5, 5)) {
            if (e instanceof org.bukkit.entity.LivingEntity le && !e.equals(player)) {
                svc().damage().damage(player, le, baseDamage() * 0.5, id());
            }
        }
    }
}
