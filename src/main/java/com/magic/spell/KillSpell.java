package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.KillVisual;
import com.magic.spell.visual.SpellVisual;
import org.bukkit.ChatColor;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * 灭杀 (Kill) - Oblivio
 * 效果：处决目标 LivingEntity（OP）
 *
 * v8：演出由 createVisual() 返回的 KillVisual 完成。
 * v2：目标为 LivingEntity，可以杀玩家、动物、怪物。
 */
public class KillSpell extends Spell {

    private final Magic plugin;

    public KillSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "kill"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.kill", "☠ 灭杀"));
    }

    @Override
    public boolean requireOp() { return true; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.kill", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new KillVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        // v16: 允许对自己释放灭杀（浅色反馈）—— 移除"target.equals(caster)"判断
        //   自己杀自己：caster 已经是 target，提示词只发一次（"你对自己执行了灭杀"）
        //   杀别人：两条提示都发（caster 杀 + target 被杀）
        //
        // v24: 重新设计"灭杀 vs 不灭护盾"的交互
        //   浅色要求"直接 kill"——意味着 setHealth(0) 这种无视减伤的方式。
        //   但 v19 改用 damage(9999) 是为了让 ResurrectListener 拦下（不灭护盾能挡住）。
        //   两个需求看似冲突，实际可以这样设计：
        //
        //   **核心思路**：灭杀 setHealth(0) 直接 kill，但**检查 target 是否有不灭护盾**——
        //   如果有护盾，调用 ResurrectSpell.onTrigger / onTriggerMob 消耗护盾 + target 不死；
        //   如果没护盾，target 直接死亡。
        //
        //   这种设计的好处：
        //   - 灭杀无视一切减伤（直接 setHealth）
        //   - 不灭护盾能挡（caster 检查 hasShield 主动调 onTrigger）
        //   - 不依赖 EntityDamageEvent 管线
        //   - 不绕过 RESISTANCE 减伤（因为 setHealth 不触发伤害事件，RESISTANCE 不影响 setHealth）
        //
        //   关键点：ResurrectSpell.onTrigger 已经做 shielded.remove + 取消 aura + buff/法阵
        //   —— 一次性消耗品的语义保留。
        ResurrectSpell resurrect = (ResurrectSpell) plugin.getSpellManager().get("resurrect");
        boolean hasShield = resurrect != null && resurrect.isEnabled()
            && resurrect.hasShield(target.getUniqueId());

        if (hasShield) {
            // 有不灭护盾：caster 触发不灭（消耗护盾 + target 不死 + 加 buff）
            // 注意：不调 setHealth(0) —— onTrigger 内部已经 setHealth(MaxHp)（仅 Player）
            if (target instanceof Player player) {
                resurrect.onTrigger(player);
            } else {
                resurrect.onTriggerMob(target);
            }
        } else {
            // 没不灭护盾：直接 kill，无视一切减伤/RESISTANCE/无敌/保护附魔
            // setHealth(0) 不触发 EntityDamageEvent，所以 RESISTANCE/无敌不影响
            target.setHealth(0);
        }

        // 提示词
        if (target.equals(caster)) {
            caster.sendMessage(ChatColor.DARK_RED + "✦ 你对自己执行了灭杀");
        } else {
            caster.sendMessage(ChatColor.DARK_RED + "✦ 你对 " + target.getName() + " 执行了灭杀");
            if (target instanceof Player tp) {
                tp.sendMessage(ChatColor.DARK_RED + "✦ 你被 " + caster.getName() + " 灭杀了");
            }
        }
    }
}
