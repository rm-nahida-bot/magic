package io.nahida.magic.api;

import io.nahida.magic.MagicPlugin;

/**
 * 法术抽象基类（修复 B18：提供 services 字段）
 * 13 个 spell 实现继承这个，避免每个都重写 setup
 */
public abstract class AbstractSpell implements Spell {
    protected SpellServices services;

    @Override
    public void setup(SpellServices services) {
        this.services = services;
    }

    protected SpellServices svc() {
        if (services == null) {
            // 回退到 getInstance（防止未 setup 就调用）
            return new SpellServices(
                MagicPlugin.getInstance().getManaManager(),
                MagicPlugin.getInstance().getBarrageManager(),
                MagicPlugin.getInstance().getDamageHandler(),
                MagicPlugin.getInstance().getDataStore()
            );
        }
        return services;
    }
}
