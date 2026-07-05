package io.nahida.magic.mana;

import io.nahida.magic.MagicPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * 法力恢复 + HUD 显示（每 tick）
 */
public class ManaRegenTask extends BukkitRunnable {
    private final ManaManager mana;
    private int tickCounter = 0;

    public ManaRegenTask(MagicPlugin plugin, ManaManager mana) {
        // 修复 B3：plugin 参数保留兼容，但不再保存为字段
        this.mana = mana;
    }

    @Override
    public void run() {
        tickCounter++;
        // 每 tick 恢复 1 点（可由金属块加成提升，参考 UsefulMagic V1.0）
        for (Player p : Bukkit.getOnlinePlayers()) {
            int regen = 1;
            mana.regen(p, regen);
            // 每 5 tick 更新一次 HUD（避免太频繁）
            if (tickCounter % 5 == 0) {
                int cur = mana.getMana(p);
                int max = mana.getMaxMana(p);
                int bar = (int) (20.0 * cur / max);
                StringBuilder sb = new StringBuilder("§b✦ §3法力 §b").append(cur).append("§7/§3").append(max).append(" ");
                sb.append("§b").append("|".repeat(bar)).append("§7").append("|".repeat(20 - bar));
                p.sendActionBar(Component.text(sb.toString()));
            }
        }
    }
}
