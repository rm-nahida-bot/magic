package io.nahida.magic.altar;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.api.SpellRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class AltarListener implements Listener {

    @EventHandler
    public void onRightClick(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (AltarDetector.tryOpenGui(p, e.getClickedBlock().getLocation())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof AltarDetector.AltarHolder holder) {
            e.setCancelled(true);
            ItemStack clicked = e.getCurrentItem();
            if (clicked == null || clicked.getType() != Material.BOOK) return;
            Player p = (Player) e.getWhoClicked();
            int slot = e.getSlot();
            // 计算对应索引
            int idx = slot - 10;
            if (idx < 0 || idx >= holder.learnable().size()) return;
            Spell target = holder.learnable().get(idx);
            // 学习（需要扣蓝）
            var mana = MagicPlugin.getInstance().getManaManager();
            if (mana.getMana(p) < target.level() * 20) {
                p.sendMessage("§c学习需要 §b" + (target.level() * 20) + " §c点法力");
                return;
            }
            mana.consume(p, target.level() * 20);
            MagicPlugin.getInstance().getDataStore().learnSpell(p, target.id());
            p.sendMessage("§a✦ 学习法术 §b" + target.displayName());
            p.closeInventory();
        }
    }
}
