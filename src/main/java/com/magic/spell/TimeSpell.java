package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.SpellVisual;
import com.magic.spell.visual.TimeVisual;
import org.bukkit.ChatColor;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * 时流 (Time) - Horologium
 * 效果：白天 <-> 黑夜 切换
 *
 * v8：cast() 不再做演出，演出由 createVisual() 返回的 TimeVisual 完成。
 */
public class TimeSpell extends Spell {

    private final Magic plugin;

    public TimeSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "time"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.time", "⌛ 时流"));
    }

    @Override
    public boolean requireOp() { return false; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.time", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new TimeVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        long time = caster.getWorld().getTime();
        boolean isDay = time < 12300 || time > 23850;
        if (isDay) {
            caster.getWorld().setTime(14000L);
            caster.sendMessage(ChatColor.DARK_PURPLE + "✦ 时流已切换: 黑夜");
        } else {
            caster.getWorld().setTime(1000L);
            caster.sendMessage(ChatColor.DARK_PURPLE + "✦ 时流已切换: 白天");
        }
    }
}
