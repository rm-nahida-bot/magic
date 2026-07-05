package io.nahida.magic.altar;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.api.SpellRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * 祭坛 GUI（参考 UsefulMagic AltarBlock）
 *
 * 检测：玩家在金块/附魔台上右键 → 打开学习法术 GUI
 * 结构：1-7 槽位 7 个未学法术（按等级排序）
 */
public class AltarDetector {

    public static final String GUI_TITLE = "§d✦ 祭坛 - 学习法术";

    /**
     * 检测右键位置是否为祭坛
     * @return 是否成功打开 GUI
     */
    public static boolean tryOpenGui(Player player, Location clicked) {
        Material type = clicked.getBlock().getType();
        if (type == Material.ENCHANTING_TABLE || type == Material.GOLD_BLOCK) {
            // 检查周围 3x3 至少 4 个金块
            int gold = 0;
            for (int x = -2; x <= 2; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -2; z <= 2; z++) {
                        Location check = clicked.clone().add(x, y, z);
                        if (check.getBlock().getType() == Material.GOLD_BLOCK) gold++;
                    }
                }
            }
            if (gold >= 4) {
                openAltarGui(player);
                return true;
            }
        }
        return false;
    }

    private static void openAltarGui(Player player) {
        var known = MagicPlugin.getInstance().getDataStore().getKnownSpells(player);
        var spells = SpellRegistry.get().all();
        // 过滤：未学习的
        var learnable = spells.stream()
                .filter(s -> !known.contains(s.id()))
                .toList();
        if (learnable.isEmpty()) {
            player.sendMessage("§d✦ 你已学完所有法术");
            return;
        }
        AltarHolder holder = new AltarHolder(learnable);
        Inventory gui = player.getServer().createInventory(holder, 27, Component.text(GUI_TITLE));
        // 填 7 个槽位为法术图鉴
        int slot = 10;
        for (Spell s : learnable) {
            if (slot > 16) break;
            var icon = new org.bukkit.inventory.ItemStack(Material.BOOK);
            var meta = icon.getItemMeta();
            meta.displayName(Component.text("§b✦ " + s.displayName()));
            meta.lore(java.util.List.of(
                Component.text("§7等级: §b" + s.level()),
                Component.text("§7蓝耗: §b" + (int) s.baseCost()),
                Component.text("§7点击学习")
            ));
            icon.setItemMeta(meta);
            gui.setItem(slot, icon);
            slot++;
        }
        player.openInventory(gui);
    }

    public static class AltarHolder implements InventoryHolder {
        private final java.util.List<Spell> learnable;

        public AltarHolder(java.util.List<Spell> learnable) {
            this.learnable = learnable;
        }
        public java.util.List<Spell> learnable() { return learnable; }

        @Override
        public @NotNull Inventory getInventory() {
            return null; // Paper 创建时已传入，这里只是标记
        }
    }
}
