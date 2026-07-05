package io.nahida.magic.storage;

import io.nahida.magic.MagicPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Set;

/**
 * 玩家数据存储（PDC 持久化）
 *
 * 修复 B16：用 JSON 编码（防止未来 ID 含特殊字符出错）
 * 不引外部 JSON 库（用最简字符串编码）：
 *   ["spell1","spell2","spell3"]
 */
public class PlayerDataStore {
    private final MagicPlugin plugin;
    private final NamespacedKey knownSpellsKey;

    public PlayerDataStore(MagicPlugin plugin) {
        this.plugin = plugin;
        this.knownSpellsKey = new NamespacedKey(plugin, "known_spells");
    }

    public Set<String> getKnownSpells(Player p) {
        PersistentDataContainer pdc = p.getPersistentDataContainer();
        String data = pdc.get(knownSpellsKey, PersistentDataType.STRING);
        Set<String> result = new HashSet<>();
        if (data == null || data.isEmpty() || "[]".equals(data)) return result;
        // 解析 ["a","b","c"]
        if (data.startsWith("[") && data.endsWith("]")) {
            String inner = data.substring(1, data.length() - 1);
            if (inner.isEmpty()) return result;
            // 按 ""," 分割
            for (String item : inner.split(",(?=\")")) {
                String trimmed = item.trim();
                if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                    result.add(trimmed.substring(1, trimmed.length() - 1));
                }
            }
        }
        return result;
    }

    public void learnSpell(Player p, String spellId) {
        Set<String> known = getKnownSpells(p);
        if (known.add(spellId)) {
            saveSpells(p, known);
        }
    }

    public boolean knowsSpell(Player p, String spellId) {
        return getKnownSpells(p).contains(spellId);
    }

    public boolean forgetSpell(Player p, String spellId) {
        Set<String> known = getKnownSpells(p);
        if (known.remove(spellId)) {
            saveSpells(p, known);
            return true;
        }
        return false;
    }

    private void saveSpells(Player p, Set<String> spells) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (String s : spells) {
            if (!first) sb.append(",");
            sb.append("\"").append(s.replace("\\", "\\\\").replace("\"", "\\\"")).append("\"");
            first = false;
        }
        sb.append("]");
        p.getPersistentDataContainer().set(knownSpellsKey, PersistentDataType.STRING, sb.toString());
    }

    public void markDirty(Player p) {
        // PDC 自动持久化
    }
}
