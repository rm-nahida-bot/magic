package io.nahida.magic.api;

import io.nahida.magic.barrage.BarrageManager;
import io.nahida.magic.damage.MagicDamageHandler;
import io.nahida.magic.mana.ManaManager;
import io.nahida.magic.storage.PlayerDataStore;

/**
 * 服务容器（修复 B18：替代 getInstance() 反模式）
 * 通过构造注入到 Spell，避免静态依赖
 */
public record SpellServices(
    ManaManager mana,
    BarrageManager barrage,
    MagicDamageHandler damage,
    PlayerDataStore store
) {}
