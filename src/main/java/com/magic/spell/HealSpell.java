package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.HealVisual;
import com.magic.spell.visual.SpellVisual;
import org.bukkit.ChatColor;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * 治愈 (Heal) - Vitalis
 * 效果（对玩家）：满血 + 再生II(10s) + 饱和(30s) + 清除所有负面效果 + 解除禁锢
 * 效果（对非玩家 LivingEntity）：回满血 + 再生II(10s)
 *
 * v8：cast() 不再做演出，演出由 createVisual() 返回的 HealVisual 完成。
 * 演出完成回调触发 SpellManager.execute() → 调本 cast()。
 */
public class HealSpell extends Spell {

    private final Magic plugin;

    public HealSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "heal"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.heal", "❀ 治愈"));
    }

    @Override
    public boolean requireOp() { return false; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.heal", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new HealVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        applyEffects(caster, target);
        caster.sendMessage(ChatColor.GREEN + "✦ 你对 " + getDisplayName(target) + " 施放了治愈");
        if (target instanceof Player tp && !tp.equals(caster)) {
            tp.sendMessage(ChatColor.GREEN + "✦ 你被 " + caster.getName() + " 治愈了");
        }
    }

    private void applyEffects(Player caster, LivingEntity target) {
        if (target.isDead()) return;
        target.setHealth(target.getMaxHealth());
        target.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1));

        // v22: 治愈对所有 LivingEntity 都解除禁锢（修复"对怪物不解禁"的 bug）
        //   之前只对 Player 调用 bind.release(tp)——怪物被禁锢后治愈不会解除
        //   现在改为所有 LivingEntity 都调 bind.release(target)，Mob 的 AI 也会还原
        var bind = (BindSpell) plugin.getSpellManager().get("bind");
        if (bind != null) {
            bind.release(target);
        }

        if (target instanceof Player tp) {
            tp.setFoodLevel(20);
            tp.setSaturation(20f);
            for (PotionEffect effect : tp.getActivePotionEffects()) {
                var cat = effect.getType().getEffectCategory();
                if (cat != org.bukkit.potion.PotionEffectType.Category.BENEFICIAL) {
                    tp.removePotionEffect(effect.getType());
                }
            }
        }
    }

    private String getDisplayName(LivingEntity target) {
        return target instanceof Player tp ? tp.getName() : target.getName();
    }
}
