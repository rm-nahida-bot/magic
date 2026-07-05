package io.nahida.magic.mana;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.storage.PlayerDataStore;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * 法力管理（参考 UsefulMagic Player.mana/maxMana）
 */
public class ManaManager {
    private final MagicPlugin plugin;
    private final PlayerDataStore store;
    private final NamespacedKey manaKey;
    private final NamespacedKey maxManaKey;

    public static final int DEFAULT_MAX_MANA = 100;

    public ManaManager(MagicPlugin plugin, PlayerDataStore store) {
        this.plugin = plugin;
        this.store = store;
        this.manaKey = new NamespacedKey(plugin, "mana");
        this.maxManaKey = new NamespacedKey(plugin, "max_mana");
    }

    public int getMana(Player p) {
        return read(p, manaKey, DEFAULT_MAX_MANA);
    }

    public int getMaxMana(Player p) {
        return read(p, maxManaKey, DEFAULT_MAX_MANA);
    }

    public void setMana(Player p, int value) {
        write(p, manaKey, Math.max(0, Math.min(value, getMaxMana(p))));
        sync(p);
    }

    public void setMaxMana(Player p, int value) {
        write(p, maxManaKey, Math.max(1, value));
        if (getMana(p) > value) setMana(p, value);
        sync(p);
    }

    /**
     * 修复 B1+B6+B7：用 Math.ceil 支持浮点扣蓝
     * 例：cost=0.2 → ceil=1，扣 1 点蓝
     * 例：cost=15.0 → ceil=15，扣 15 点
     */
    public boolean consume(Player p, double cost) {
        int integerCost = (int) Math.ceil(cost);
        if (getMana(p) < integerCost) return false;
        setMana(p, getMana(p) - integerCost);
        return true;
    }

    public void regen(Player p, int amount) {
        setMana(p, getMana(p) + amount);
    }

    private int read(Player p, NamespacedKey key, int def) {
        PersistentDataContainer pdc = p.getPersistentDataContainer();
        Integer v = pdc.get(key, PersistentDataType.INTEGER);
        return v == null ? def : v;
    }

    private void write(Player p, NamespacedKey key, int value) {
        PersistentDataContainer pdc = p.getPersistentDataContainer();
        pdc.set(key, PersistentDataType.INTEGER, value);
    }

    private void sync(Player p) {
        // HUD 推送在 ManaBarHud 里
        store.markDirty(p);
    }

    public void saveAll() {
        // PDC 自动持久化，无需额外保存
    }
}
