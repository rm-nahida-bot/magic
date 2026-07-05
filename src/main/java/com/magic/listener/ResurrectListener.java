package com.magic.listener;

import com.magic.Magic;
import com.magic.spell.ResurrectSpell;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * 不灭护盾监听器
 * 当带有不灭护盾的实体受到致命伤害时，取消伤害并触发不灭效果
 *
 * v22 修复"对非玩家实体不灭触发后不取消"的 bug：
 *   之前只对 Player 触发 onDamage，怪物被施加不灭后被 KillSpell 触发致命伤害时
 *   ResurrectListener.onDamage 直接 return——怪物仍然死亡。
 *   修复：onDamage 同时处理 Player 和 Mob；对 Player 触发完整 onTrigger（回血+buff+法阵），
 *         对 Mob 触发简化的清理（取消伤害 + 清理 shielded + 简单粒子）——Mob 不能加 PotionEffect。
 *
 * 致命判定：event.getFinalDamage() >= target.getHealth()
 *   - 直接用 finalDamage 与当前血量比较，避免最终血量为负时漏判
 *   - 与其它减伤（抗性、保护）兼容
 */
public class ResurrectListener implements Listener {

    private final Magic plugin;

    public ResurrectListener(Magic plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        // v22: 不再限制为 Player——Mob 也支持（但 onTrigger 调用方式不同）
        if (entity instanceof Player player && !player.isOnline()) return;

        ResurrectSpell resurrect = (ResurrectSpell) plugin.getSpellManager().get("resurrect");
        if (resurrect == null || !resurrect.isEnabled()) return;
        if (!resurrect.hasShield(entity.getUniqueId())) return;

        double currentHp = entity.getHealth();
        double finalDamage = event.getFinalDamage();

        // 致命判定：单次伤害能直接带走（不依赖 finalHp 计算）
        if (finalDamage < currentHp) return;

        // 致命伤害：取消 + 触发不灭
        event.setCancelled(true);
        if (entity instanceof Player player) {
            resurrect.onTrigger(player);
        } else {
            // v22: 对非玩家实体调简化清理（只清理 shielded + auraTasks + 简单粒子）
            resurrect.onTriggerMob(entity);
        }
    }
}