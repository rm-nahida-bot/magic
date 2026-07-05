package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.GiveVisual;
import com.magic.spell.visual.SpellVisual;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * 赐予 (Give) - Donum
 * 效果：把自己副手物品 + 1 刷到目标物品栏（OP）
 *
 * v8：演出由 createVisual() 返回的 GiveVisual 完成。
 * 注意：getInventory 是 Player 专属，所以目标非玩家时拒绝施放。
 */
public class GiveSpell extends Spell {

    private final Magic plugin;

    public GiveSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "give"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.give", "✦ 赐予"));
    }

    @Override
    public boolean requireOp() { return true; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.give", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new GiveVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        if (!(target instanceof Player tp)) {
            caster.sendMessage(ChatColor.RED + "✦ 赐予只能给玩家");
            return;
        }
        ItemStack hand = caster.getInventory().getItemInOffHand();
        if (hand == null || hand.getType() == Material.AIR) {
            caster.sendMessage(ChatColor.RED + "✦ 赐予需要副手持物");
            return;
        }
        ItemStack give = hand.clone();
        give.setAmount(1);
        if (tp.getInventory().firstEmpty() == -1) {
            tp.getWorld().dropItem(tp.getLocation(), give);
        } else {
            tp.getInventory().addItem(give);
        }
        caster.sendMessage(ChatColor.WHITE + "✦ 你赐予了 " + tp.getName() + " 1 个 " + hand.getType().name());
        if (!tp.equals(caster)) {
            tp.sendMessage(ChatColor.WHITE + "✦ 你获得了 " + caster.getName() + " 的赐予");
        }
    }
}
