package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.SpellVisual;
import com.magic.spell.visual.SummonVisual;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SpawnEggMeta;

/**
 * 召唤 (Summon) - Evocatio
 * 效果：把自己副手的刷怪蛋对应的实体召唤到面前（OP）
 *
 * v8：演出由 createVisual() 返回的 SummonVisual 完成。
 * v3 修复：1.21.8 后 CraftMetaSpawnEgg.getSpawnedType() 必须先 check item type，
 *         直接从 Material 推 EntityType，绕开此限制。
 */
public class SummonSpell extends Spell {

    private final Magic plugin;

    public SummonSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "summon"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.summon", "☆ 召唤"));
    }

    @Override
    public boolean requireOp() { return true; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.summon", true);
    }

    @Override
    public SpellVisual createVisual(Player caster, LivingEntity target) {
        return new SummonVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        ItemStack hand = caster.getInventory().getItemInOffHand();
        if (hand == null || hand.getType() == Material.AIR) {
            caster.sendMessage(ChatColor.RED + "✦ 召唤需要副手持刷怪蛋");
            return;
        }
        EntityType entityType = resolveEntityType(hand);
        if (entityType == null || entityType == EntityType.UNKNOWN || !entityType.isSpawnable()) {
            caster.sendMessage(ChatColor.RED + "✦ 需要手持刷怪蛋才能召唤");
            return;
        }
        var spawnLoc = caster.getLocation().add(caster.getLocation().getDirection().multiply(2));
        caster.getWorld().spawnEntity(spawnLoc, entityType);
        caster.sendMessage(ChatColor.LIGHT_PURPLE + "✦ 召唤成功: " + entityType.name());
    }

    /**
     * 从刷怪蛋 Material 反查 EntityType（1.21+ 推荐做法，绕开 SpawnEggMeta.getSpawnedType() 的 check 限制）。
     */
    private EntityType resolveEntityType(ItemStack hand) {
        Material mat = hand.getType();
        if (mat.name().endsWith("_SPAWN_EGG")) {
            String entityId = mat.name().replace("_SPAWN_EGG", "").toLowerCase();
            NamespacedKey key = NamespacedKey.minecraft(entityId);
            EntityType type = Registry.ENTITY_TYPE.get(key);
            if (type != null && type != EntityType.UNKNOWN) {
                return type;
            }
        }
        if (hand.getItemMeta() instanceof SpawnEggMeta eggMeta) {
            try {
                EntityType type = eggMeta.getSpawnedType();
                if (type != null && type != EntityType.UNKNOWN) {
                    return type;
                }
            } catch (UnsupportedOperationException ignored) {
                // path 1 已处理
            }
        }
        return null;
    }
}
