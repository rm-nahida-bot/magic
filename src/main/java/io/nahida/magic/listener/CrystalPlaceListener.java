package io.nahida.magic.listener;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.formation.FormationManager;
import org.bukkit.Material;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * 阵法激活：手持法杖右键末影水晶 → 激活阵法
 * - 阻止爆炸破坏水晶（防止阵法突然崩溃）
 */
public class CrystalPlaceListener implements Listener {

    /**
     * 修复 B9：阻止水晶被爆炸破坏（保留阵法结构）
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> b.getType() == Material.END_CRYSTAL);
        // 同步移除阵法中已破坏的水晶记录
        FormationManager fm = MagicPlugin.getInstance().getFormationManager();
        for (var f : fm.getActiveFormations()) {
            f.getCrystals().removeIf(loc -> {
                if (loc.getWorld() == null) return true;
                return loc.getBlock().getType() != Material.END_CRYSTAL;
            });
        }
    }

    /**
     * 修复 B8：右键末影水晶 + 持有法杖 → 激活阵法
     */
    @EventHandler
    public void onRightClickCrystal(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null) return;
        if (e.getClickedBlock().getType() != Material.END_CRYSTAL) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        var hand = p.getInventory().getItemInMainHand();
        if (!io.nahida.magic.wand.MagicWand.isMagicWand(hand)) {
            p.sendMessage("§c需要用法杖右键末影水晶来激活阵法");
            return;
        }
        e.setCancelled(true);
        MagicPlugin.getInstance().getFormationManager().tryActivate(p, e.getClickedBlock().getLocation());
    }
}
