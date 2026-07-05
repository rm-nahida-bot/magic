package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

public class ChargingSpell extends AbstractSpell {
    @Override public String id() { return "charging"; }
    @Override public String displayName() { return "蓄力击"; }
    @Override public int level() { return 1; }
    @Override public double baseCost() { return 10; }
    @Override public double baseDamage() { return 6; }
    @Override public int usageTicks() { return 20; }
    @Override public int cooldownTicks() { return 30; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) {
            player.sendMessage("§c法力不足");
            return;
        }
        // 强化下一次近战攻击（简化：直接打 8 格范围）
        for (var e : player.getNearbyEntities(8, 8, 8)) {
            if (e instanceof org.bukkit.entity.LivingEntity le && !e.equals(player)) {
                svc().damage().damage(player, le, baseDamage() * 1.5, id());
            }
        }
    }
}
