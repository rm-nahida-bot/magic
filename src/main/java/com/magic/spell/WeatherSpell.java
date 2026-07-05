package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.SpellVisual;
import com.magic.spell.visual.WeatherVisual;
import org.bukkit.ChatColor;
import org.bukkit.WeatherType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 天象 (Weather) - Meteora
 * 效果：循环切换 晴天 -> 雨天 -> 雷暴 -> 晴天 ...
 *
 * v8：cast() 不再做演出，演出由 createVisual() 返回的 WeatherVisual 完成。
 */
public class WeatherSpell extends Spell {

    private final Magic plugin;
    private static final AtomicInteger weatherIndex = new AtomicInteger(0);

    public WeatherSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "weather"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.weather", "☀ 天象"));
    }

    @Override
    public boolean requireOp() { return false; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.weather", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new WeatherVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        applyWeather(caster);
        caster.sendMessage(ChatColor.AQUA + "✦ 天象已改变: " + getWeatherName());
    }

    private void applyWeather(Player caster) {
        int idx = Math.floorMod(weatherIndex.incrementAndGet(), 3);
        switch (idx) {
            case 0 -> {
                caster.getWorld().setStorm(false);
                caster.getWorld().setThundering(false);
                caster.setPlayerWeather(WeatherType.CLEAR);
            }
            case 1 -> {
                caster.getWorld().setStorm(true);
                caster.getWorld().setThundering(false);
                caster.setPlayerWeather(WeatherType.DOWNFALL);
            }
            case 2 -> {
                caster.getWorld().setStorm(true);
                caster.getWorld().setThundering(true);
                caster.setPlayerWeather(WeatherType.DOWNFALL);
            }
        }
    }

    private String getWeatherName() {
        int idx = Math.floorMod(weatherIndex.get(), 3);
        return switch (idx) {
            case 0 -> "晴天";
            case 1 -> "雨天";
            case 2 -> "雷暴";
            default -> "未知";
        };
    }
}
