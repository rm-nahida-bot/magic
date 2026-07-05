package io.nahida.magic.listener;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.wand.MagicWand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 滚轮切换法术（修复 v1.0 timing bug）
 *
 * 设计：
 * - 玩家当前手持法杖时滚动滚轮 → 切换法术（不切 hotbar 槽位）
 * - 玩家手持其他物品 → 正常切槽位
 *
 * 这样既修了 v1.0 的 timing 问题，又不引入"无法切物品"的问题
 */
public class WandSwapListener implements Listener {

    public WandSwapListener(MagicPlugin plugin) {
        // 修复 B13：plugin 参数保留兼容
    }

    @EventHandler
    public void onScroll(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        ItemStack previous = p.getInventory().getItem(e.getPreviousSlot());

        // 只在从法杖槽位滚走时拦截（previousSlot 持法杖）
        if (MagicWand.isMagicWand(previous)) {
            var spell = MagicWand.nextSpell(previous);
            if (spell != null) {
                p.sendMessage("§d✦ → §b" + spell.displayName());
            }
            // 仍然要取消：否则新槽位的物品会"闪现"，而且再次滚回去会重复触发
            e.setCancelled(true);
            // 提示：法杖切法术后，热键栏仍停留在原槽位（仍持法杖）
        }
    }
}
