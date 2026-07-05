package io.nahida.magic.damage;

import io.nahida.magic.MagicPlugin;

import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * 命名空间魔法伤害（Paper 1.21+ DamageSource API）
 */
public class MagicDamageHandler {
    // 修复 B14：删除未使用的 magicDamageKey（语义化 metadata 后续可补）
    public MagicDamageHandler(MagicPlugin plugin) {
        // plugin 参数保留兼容
    }

    public void damage(Player attacker, Entity target, double amount, String spellId) {
        if (target.isDead() || target.isInvulnerable()) return;
        if (!(target instanceof LivingEntity living)) return;
        // Paper 1.21: DamageSource.builder
        DamageSource source = DamageSource.builder(DamageType.MAGIC)
                .withDirectEntity(attacker)
                .withCausingEntity(attacker)
                .build();
        living.damage(amount, source);
    }
}
