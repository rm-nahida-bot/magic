package com.magic.spell;

import com.magic.Magic;
import com.magic.spell.visual.SpellVisual;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 阵法注册 + 管理器
 *
 * 目标系统（v2）：
 * - 单独右键：caster 用视线寻找最近的 LivingEntity（玩家、动物、怪物皆可）
 * - Shift+右键：target 直接锁定 caster（对自己释放）
 * - Shift+滚轮：纯切换，WandListener 拦截槽位切换
 *
 * 视觉演出系统（v8）：
 * - execute() 改为异步：调 spell.createVisual() 拿到视觉对象
 * - SpellVisual.play() 内部跑 BukkitRunnable，演出完成后回调 onCast()
 * - onCast() 调用 spell.cast() 执行实际效果
 */
public class SpellManager {

    private final Magic plugin;
    private final Map<String, Spell> spells = new LinkedHashMap<>();
    // 正在演出的视觉对象（caster uuid -> SpellVisual），防止同 caster 同时跑两个演出
    private final Map<UUID, SpellVisual> activeVisuals = new HashMap<>();

    public SpellManager(Magic plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        register(new HealSpell(plugin));
        register(new WeatherSpell(plugin));
        register(new TimeSpell(plugin));
        register(new GiveSpell(plugin));
        register(new SummonSpell(plugin));
        register(new KillSpell(plugin));
        register(new BindSpell(plugin));
        register(new ResurrectSpell(plugin));
    }

    public void register(Spell spell) {
        spells.put(spell.getId(), spell);
    }

    public Spell get(String id) {
        return spells.get(id);
    }

    public Map<String, Spell> all() {
        return spells;
    }

    public Magic getPlugin() {
        return plugin;
    }

    public void cleanup() {
        for (Spell s : spells.values()) {
            if (s instanceof BindSpell bind) {
                bind.cleanupAll();
            }
            if (s instanceof ResurrectSpell resurrect) {
                resurrect.cleanup();
            }
        }
        for (SpellVisual v : activeVisuals.values()) {
            v.stop();
        }
        activeVisuals.clear();
    }

    /**
     * 启动施法视觉演出 → 演出完成后调用 spell.cast()
     *
     * @param caster   施法者
     * @param spellId  阵法 ID
     * @param target   被作用目标（来自 WandListener：单独右键=视线目标，Shift+右键=caster 自己）
     */
    public void execute(Player caster, String spellId, LivingEntity target) {
        Spell spell = spells.get(spellId);
        if (spell == null || !spell.isEnabled()) return;

        // 权限检查
        if (spell.requireOp() && !caster.isOp()) {
            caster.sendMessage("§c该魔法需要 OP 权限");
            return;
        }

        // target 兜底：避免 NPE
        LivingEntity finalTarget = target != null ? target : caster;

        // 同 caster 同时只能演一个：取消旧的
        SpellVisual old = activeVisuals.remove(caster.getUniqueId());
        if (old != null) old.stop();

        // 创建视觉对象
        SpellVisual visual = spell.createVisual(caster, finalTarget);
        if (visual == null) {
            // 无视觉，fallback 立即 cast（兼容老逻辑）
            spell.cast(caster, finalTarget);
            return;
        }
        activeVisuals.put(caster.getUniqueId(), visual);
        // play() 内部起 BukkitRunnable，演出完自动调 onCast 回调
        visual.play(() -> {
            // 演出完成 → 执行实际效果
            activeVisuals.remove(caster.getUniqueId());
            try {
                spell.cast(caster, finalTarget);
            } catch (Throwable ex) {
                plugin.getLogger().warning("Spell cast failed [" + spell.getId() + "]: " + ex.getMessage());
            }
        });
    }

    /**
     * 获取玩家视线方向 5 格内最近的 LivingEntity（玩家、动物、怪物等）。
     * dot > 0.85 对应约 30° 锥角，避免误判旁边的目标。
     *
     * 返回 null 表示视线内没有可用目标，WandListener 此时应把 target 回退为 caster。
     */
    public LivingEntity getLookedAt(Player player) {
        var eyeLoc = player.getEyeLocation();
        var dir = eyeLoc.getDirection();
        LivingEntity closest = null;
        double minDist = 5.0;
        for (var entity : player.getWorld().getNearbyEntities(eyeLoc, 5.0, 5.0, 5.0)) {
            if (!(entity instanceof LivingEntity le)) continue;
            if (le.equals(player)) continue;
            // 跳过已死亡目标
            if (le.isDead()) continue;
            var toTarget = le.getEyeLocation().toVector().subtract(eyeLoc.toVector());
            double dist = toTarget.length();
            if (dist >= minDist) continue;
            toTarget.normalize();
            double dot = dir.dot(toTarget);
            if (dot > 0.85) {
                minDist = dist;
                closest = le;
            }
        }
        return closest;
    }
}
