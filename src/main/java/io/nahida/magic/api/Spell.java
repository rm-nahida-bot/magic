package io.nahida.magic.api;

import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

/**
 * 法术接口（仿 UsefulMagic MagicItem 抽象）
 *
 * 修复 B18：通过 SpellServices 注入所需服务
 */
public interface Spell {
    String id();
    String displayName();
    int level();
    double baseCost();
    double baseDamage();
    int usageTicks();
    int cooldownTicks();

    /**
     * 设置服务（由 MagicPlugin 在注册时调用）
     */
    default void setup(SpellServices services) {}

    void cast(Player player, Action action);
    default void tick(Player player, int chargeTick) {}
}
