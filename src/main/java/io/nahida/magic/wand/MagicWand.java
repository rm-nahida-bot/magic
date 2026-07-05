package io.nahida.magic.wand;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.api.SpellRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * 法杖物品（最简：内置法术 + 滚轮切换）
 */
public class MagicWand {
    public static final NamespacedKey WAND_LEVEL_KEY =
            new NamespacedKey(MagicPlugin.getInstance(), "wand_level");
    public static final NamespacedKey SELECTED_SPELL_KEY =
            new NamespacedKey(MagicPlugin.getInstance(), "selected_spell");

    public static ItemStack create(WandLevel level) {
        ItemStack stack = new ItemStack(switch (level) {
            case WOOD -> Material.STICK;
            case IRON -> Material.IRON_SWORD;
            case GOLD -> Material.GOLDEN_SWORD;
            case DIAMOND -> Material.DIAMOND_SWORD;
            case NETHERITE -> Material.NETHERITE_SWORD;
        });
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text("§d✦ " + level.display));
        meta.getPersistentDataContainer().set(WAND_LEVEL_KEY, PersistentDataType.INTEGER, level.level);
        // 默认选中第一个注册的法术
        Spell first = SpellRegistry.get().all().stream().filter(s -> s.level() <= level.level).findFirst().orElse(null);
        if (first != null) {
            meta.getPersistentDataContainer().set(SELECTED_SPELL_KEY, PersistentDataType.STRING, first.id());
        }
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("§7等级: §b" + level.level + " §7| §b" + level.maxSpells + " 槽位"));
        lore.add(Component.text("§7滚轮切换法术"));
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    public static boolean isMagicWand(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        return stack.getItemMeta().getPersistentDataContainer().has(WAND_LEVEL_KEY);
    }

    public static int getWandLevel(ItemStack stack) {
        if (!isMagicWand(stack)) return 0;
        return stack.getItemMeta().getPersistentDataContainer().getOrDefault(WAND_LEVEL_KEY, PersistentDataType.INTEGER, 1);
    }

    public static Spell getSelectedSpell(ItemStack stack) {
        if (!isMagicWand(stack)) return null;
        String id = stack.getItemMeta().getPersistentDataContainer().get(SELECTED_SPELL_KEY, PersistentDataType.STRING);
        if (id == null) return null;
        return SpellRegistry.get().get(id);
    }

    /**
     * 切换到下一个法术（跳过等级不匹配）
     */
    public static Spell nextSpell(ItemStack stack) {
        if (!isMagicWand(stack)) return null;
        int level = getWandLevel(stack);
        List<Spell> valid = SpellRegistry.get().all().stream().filter(s -> s.level() <= level).toList();
        if (valid.isEmpty()) return null;
        Spell current = getSelectedSpell(stack);
        int idx = current == null ? -1 : valid.indexOf(current);
        Spell next = valid.get((idx + 1) % valid.size());
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(SELECTED_SPELL_KEY, PersistentDataType.STRING, next.id());
        stack.setItemMeta(meta);
        return next;
    }

    public static Spell prevSpell(ItemStack stack) {
        if (!isMagicWand(stack)) return null;
        int level = getWandLevel(stack);
        List<Spell> valid = SpellRegistry.get().all().stream().filter(s -> s.level() <= level).toList();
        if (valid.isEmpty()) return null;
        Spell current = getSelectedSpell(stack);
        int idx = current == null ? 0 : valid.indexOf(current);
        Spell prev = valid.get((idx - 1 + valid.size()) % valid.size());
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(SELECTED_SPELL_KEY, PersistentDataType.STRING, prev.id());
        stack.setItemMeta(meta);
        return prev;
    }
}
