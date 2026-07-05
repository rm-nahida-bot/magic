package com.magic.wand;

import com.magic.Magic;
import com.magic.spell.BindSpell;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 魔法杖监听器
 * - 持杖 Shift + 滚轮 切换魔法（阻止切槽位）
 * - 持杖 右键 释放魔法（视线目标；Shift+右键时目标为自己）
 * - 玩家头顶持续显示当前选中的魔法
 *
 * v2 修复：
 * 1) Shift+滚轮：不再依赖 setCancelled(true)，改用 server-tick 强制把槽位写回 prev slot
 *    —— Paper 1.21 上 PlayerItemHeldEvent.setCancelled 偶尔无法阻止客户端切槽
 * 2) 右键增加 5 tick 去抖动冷却，避免 Paper 1.21 客户端多发 useItem packet 触发三次
 * 3) 视线目标从 Player-only 扩展为 LivingEntity（SpellManager.getLookedAt）
 * 4) Shift+右键 = 自指（target = caster）
 */
public class WandListener implements Listener {

    private final Magic plugin;
    public static final NamespacedKey WAND_KEY = new NamespacedKey("magic", "magic_wand");
    public static final NamespacedKey SPELL_KEY = new NamespacedKey("magic", "selected_spell");

    /** 每玩家右键触发冷却（tick），防 Paper 1.21 客户端多发 packet */
    private static final long RIGHT_CLICK_COOLDOWN_TICKS = 5L;
    /** 每玩家最近一次右键时间（系统毫秒），用于去抖动 */
    private final Map<UUID, Long> lastRightClickMs = new HashMap<>();

    public WandListener(Magic plugin) {
        this.plugin = plugin;
        // 启动头顶指示器调度
        Bukkit.getScheduler().runTaskTimer(plugin, this::updateIndicators, 20L, 5L);
    }

    public static ItemStack createWand() {
        ItemStack wand = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = wand.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "✦ Magic Wand");
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Shift + 滚轮 切换魔法");
        lore.add(ChatColor.GRAY + "右键 对视线目标释放");
        lore.add(ChatColor.GRAY + "Shift + 右键 对自己释放");
        meta.setLore(lore);
        meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(WAND_KEY, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(SPELL_KEY, PersistentDataType.STRING, "heal");
        wand.setItemMeta(meta);
        return wand;
    }

    public static boolean isWand(ItemStack item) {
        if (item == null || item.getType() != Material.BLAZE_ROD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(WAND_KEY, PersistentDataType.BYTE);
    }

    public static String getSelectedSpell(ItemStack wand) {
        ItemMeta meta = wand.getItemMeta();
        if (meta == null) return "heal";
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.getOrDefault(SPELL_KEY, PersistentDataType.STRING, "heal");
    }

    public static void setSelectedSpell(ItemStack wand, String spellId) {
        ItemMeta meta = wand.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(SPELL_KEY, PersistentDataType.STRING, spellId);
        wand.setItemMeta(meta);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        lastRightClickMs.remove(player.getUniqueId());
        var bind = (BindSpell) plugin.getSpellManager().get("bind");
        if (bind != null) {
            bind.cleanup(player);
        }
    }

    /**
     * Shift + 滚轮 切换魔法（v2 修复）：
     * - 不再依赖 event.setCancelled(true)（Paper 1.21 上不稳定）
     * - 在 server tick 下一拍强制把 held slot 写回 prevSlot
     */
    @EventHandler
    public void onItemHeldChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();

        // 仅当当前手持魔法杖 + Shift 时才触发切换
        ItemStack hand = player.getInventory().getItem(event.getPreviousSlot());
        if (!isWand(hand) || !player.isSneaking()) return;

        int prevSlot = event.getPreviousSlot();

        // 1) 先取消事件（保险）
        event.setCancelled(true);

        // 2) 计算新魔法并写入 PDC
        // v20: 滚轮方向判定用 (newSlot - prevSlot + 9) % 9
        //   Minecraft 滚轮 slot 0↔8 是相邻（不是 distant），所以简单比较 newSlot>prevSlot
        //   会把"slot 8→0 向上滚"误判成"向下滚"。
        //   正确算法：(newSlot - prevSlot + 9) % 9 == 1 表示向前（向上滚），== 8 表示向后（向下滚）
        //   - 0→1: (1-0+9)%9 = 1 → 向上滚 +1 ✓
        //   - 8→0: (0-8+9)%9 = 1 → 向上滚 +1 ✓ (跨边界也是向上滚)
        //   - 1→0: (0-1+9)%9 = 8 → 向下滚 -1 ✓
        //   - 0→8: (8-0+9)%9 = 8 → 向下滚 -1 ✓ (跨边界也是向下滚)
        int deltaMod = (event.getNewSlot() - event.getPreviousSlot() + 9) % 9;
        int dir = (deltaMod == 1) ? 1 : -1;
        String oldSpell = getSelectedSpell(hand);
        String newSpell = cycleSpell(oldSpell, dir);
        setSelectedSpell(hand, newSpell);

        // 3) 切槽位反馈（视觉 + 文案）
        var loc = player.getLocation().add(0, 2, 0);
        player.getWorld().spawnParticle(org.bukkit.Particle.WITCH, loc, 10, 0.3, 0.3, 0.3, 0.05, null, true);
        player.sendMessage(ChatColor.LIGHT_PURPLE + "✦ " + getDisplayName(newSpell));

        // 4) 下一 tick 强制把槽位写回 prevSlot（兜底：万一 setCancelled 没拦住）
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && player.getInventory().getHeldItemSlot() != prevSlot) {
                player.getInventory().setHeldItemSlot(prevSlot);
            }
        });
    }

    /**
     * 右键释放魔法（v2 修复）：
     * - 加 5 tick 去抖动冷却，避免 Paper 1.21 客户端多发 packet 触发三次
     * - Shift+右键 = target 自指（对自己释放）
     * - 单独右键 = target = 视线方向最近的 LivingEntity（找不到则回退 caster）
     */
    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isWand(hand)) return;

        // 去抖动：5 tick 内同一玩家右键只触发一次
        long now = System.currentTimeMillis();
        long last = lastRightClickMs.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < RIGHT_CLICK_COOLDOWN_TICKS * 50L) {
            event.setCancelled(true);
            return;
        }
        lastRightClickMs.put(player.getUniqueId(), now);

        event.setCancelled(true);

        String spellId = getSelectedSpell(hand);

        // 计算 target
        // v15: 强制规则——只有 shift+右键才是对自己；单独右键必须选中实体
        //   - shift+右键 = 对自己释放
        //   - 单独右键 = 视线目标，没找到就**不响应**（空气右键 = 沉默）
        LivingEntity target;
        if (player.isSneaking()) {
            target = player;
        } else {
            target = plugin.getSpellManager().getLookedAt(player);
            if (target == null) {
                // 空气右键/未选中实体 = 不响应（浅色反馈：不要默默对自己施法）
                return;
            }
        }

        plugin.getSpellManager().execute(player, spellId, target);
    }

    private String cycleSpell(String current, int dir) {
        List<String> ids = new ArrayList<>(plugin.getSpellManager().all().keySet());
        int idx = ids.indexOf(current);
        if (idx < 0) idx = 0;
        idx = (idx + dir + ids.size()) % ids.size();
        return ids.get(idx);
    }

    private void updateIndicators() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (!isWand(hand)) continue;
            String spellId = getSelectedSpell(hand);
            var loc = player.getLocation().add(0, 2.3, 0);
            org.bukkit.Particle particle = getIndicatorParticle(spellId);
            player.getWorld().spawnParticle(particle, loc, 1, 0, 0, 0, 0, getIndicatorData(particle), true);
        }
    }

    private org.bukkit.Particle getIndicatorParticle(String spellId) {
        return switch (spellId) {
            case "heal" -> org.bukkit.Particle.HAPPY_VILLAGER;
            case "weather" -> org.bukkit.Particle.DRIPPING_WATER;
            case "time" -> org.bukkit.Particle.EFFECT;
            case "give" -> org.bukkit.Particle.ENTITY_EFFECT;
            case "summon" -> org.bukkit.Particle.WITCH;
            case "kill" -> org.bukkit.Particle.SOUL_FIRE_FLAME;
            case "bind" -> org.bukkit.Particle.DAMAGE_INDICATOR;
            default -> org.bukkit.Particle.ENCHANT;
        };
    }

    private Object getIndicatorData(org.bukkit.Particle particle) {
        if (particle == org.bukkit.Particle.ENTITY_EFFECT) {
            return org.bukkit.Color.fromRGB(255, 215, 0); // 金黄
        }
        if (particle == org.bukkit.Particle.DUST) {
            return new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(255, 215, 0), 0.6f);
        }
        if (particle == org.bukkit.Particle.DUST_COLOR_TRANSITION) {
            return new org.bukkit.Particle.DustTransition(org.bukkit.Color.fromRGB(255, 215, 0), org.bukkit.Color.fromRGB(255, 100, 0), 0.8f);
        }
        return null;
    }

    private String getDisplayName(String spellId) {
        var spell = plugin.getSpellManager().get(spellId);
        return spell != null ? spell.getDisplayName() : spellId;
    }
}