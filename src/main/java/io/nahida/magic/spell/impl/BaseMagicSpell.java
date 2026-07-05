package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.api.SpellProperty;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

/**
 * 默认基础法术（占位）
 */
public class BaseMagicSpell extends AbstractSpell {
    @Override public String id() { return "base"; }
    @Override public String displayName() { return "基础"; }
    @Override public int level() { return 1; }
    @Override public double baseCost() { return 5; }
    @Override public double baseDamage() { return 1; }
    @Override public int usageTicks() { return 20; }
    @Override public int cooldownTicks() { return 10; }
    @Override public void cast(Player player, Action action) {
        player.sendMessage("§7基础法术：pong");
    }
}
