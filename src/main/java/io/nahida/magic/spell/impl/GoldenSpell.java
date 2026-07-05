package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;

import io.nahida.magic.MagicPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GoldenSpell extends AbstractSpell {
    @Override public String id() { return "golden"; }
    @Override public String displayName() { return "点金术"; }
    @Override public int level() { return 2; }
    @Override public double baseCost() { return 30; }
    @Override public double baseDamage() { return 0; }
    @Override public int usageTicks() { return 60; }
    @Override public int cooldownTicks() { return 200; }

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();
        if (!mana.consume(player, baseCost())) { player.sendMessage("§c法力不足"); return; }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            player.sendMessage("§c主手需要持有物品");
            return;
        }
        // 修复 B2：附魔物品禁止点金（防止永久丢失附魔）
        if (hand.getEnchantments().size() > 0) {
            player.sendMessage("§c附魔物品无法点金（附魔会丢失）");
            return;
        }
        int amount = hand.getAmount();

        // 修复 B2：复制 ItemMeta 到金锭（保留 displayName / lore）
        ItemStack golden = new ItemStack(Material.GOLD_INGOT, amount);
        ItemMeta oldMeta = hand.getItemMeta();
        if (oldMeta != null) {
            ItemMeta newMeta = golden.getItemMeta();
            // 复制显示名 + 加点金前缀
            String oldName = oldMeta.hasDisplayName()
                ? net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(oldMeta.displayName())
                : "物品";
            newMeta.displayName(Component.text("§6✦ " + oldName + " §7(已点金)"));
            // 复制 lore 末尾追加点金记录
            List<Component> lore = new ArrayList<>();
            if (oldMeta.hasLore()) lore.addAll(oldMeta.lore());
            lore.add(Component.text("§7§o由 " + hand.getType().name().toLowerCase().replace('_', ' ') + " 点金而成"));
            newMeta.lore(lore);
            golden.setItemMeta(newMeta);
        }
        player.getInventory().setItemInMainHand(golden);
        player.sendMessage("§6✦ 点金成功！原物品: §f" + hand.getType().name());
    }
}
