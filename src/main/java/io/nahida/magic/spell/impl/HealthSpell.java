package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

public class HealthSpell extends AbstractSpell {
    @Override public String id() { return "health"; }
    @Override public String displayName() { return "治疗"; }
    @Override public int level() { return 1; }
    @Override public double baseCost() { return 20; }
    @Override public double baseDamage() { return 0; }
    @Override public int usageTicks() { return 40; }
    @Override public int cooldownTicks() { return 100; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        double max = player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
        double newHp = Math.min(max, player.getHealth() + 8);
        player.setHealth(newHp);
        player.sendMessage("§a✦ 治疗 +8 HP");
    }
}
