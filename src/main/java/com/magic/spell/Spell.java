package com.magic.spell;

import com.magic.spell.visual.SpellVisual;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * 阵法抽象类
 * 每个阵法继承这个类，实现 cast() 方法
 *
 * v2：target 类型升级为 LivingEntity，使 Heal/Kill 等能作用于玩家以外的其他生物。
 * Spell 内部需要 Player 能力（如 getInventory、sendTitle、setHealth/Player）的自行 instanceof 判断。
 *
 * v8：新增 createVisual() 方法。SpellManager.execute() 会先调用此方法得到视觉对象，
 * 跑完演出后再调 cast()。默认返回 null（无视觉），各 spell 应重写返回专属视觉。
 */
public abstract class Spell {

    /** 阵法内部 ID（英文，用于配置 key） */
    public abstract String getId();

    /** 阵法显示名（从 config 读取） */
    public abstract String getDisplayName();

    /** 是否需要 OP 权限 */
    public abstract boolean requireOp();

    /** 是否启用 */
    public abstract boolean isEnabled();

    /** 施法入口：caster 是施法者，target 是被作用者（可能是 caster 自己） */
    public abstract void cast(Player caster, LivingEntity target);

    /**
     * 创建专属视觉演出对象（v8）。
     * 返回 null 表示无视觉，SpellManager 会立即调 cast()。
     * 默认返回 null，子类应重写返回带专属魔法阵的 SpellVisual 实例。
     *
     * @param caster 施法者（视觉跟随其位置）
     * @param target 被作用目标（视觉可参考其位置，但通常视觉跟随 caster）
     */
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return null;
    }

    /**
     * 播放施法通用前摇（光柱 + 头顶魔法符）
     * 默认实现：脚下 END_ROD 光柱 + 头顶 ENCHANT 粒子
     * force @a 让所有人可见
     */
    public void playCastAnimation(Player caster) {
        var footLoc = caster.getLocation().add(0, 0.1, 0);
        for (int i = 0; i < 10; i++) {
            caster.getWorld().spawnParticle(Particle.END_ROD,
                footLoc.clone().add(0, i * 0.3, 0), 1, 0, 0, 0, 0, null, true);
        }
        var headLoc = caster.getLocation().add(0, 2.5, 0);
        caster.getWorld().spawnParticle(Particle.ENCHANT,
            headLoc, 5, 0.3, 0.3, 0.3, 0.5, null, true);
    }
}
