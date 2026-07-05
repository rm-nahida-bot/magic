package com.magic.spell;

import com.magic.Magic;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 不灭 (Resurrect)
 * 效果：免疫一次致命伤害，触发后回满血 + 抗性V/力量II/速度II (5s)
 * 阵法：双环反向旋转（金 + 橙红） + 凤凰粒子轨迹螺旋上升
 *
 * v2：target 改为 LivingEntity，可以给任何生物施加不灭护盾
 * 但触发（onTrigger）只对 Player 生效（致命伤害事件只发给 Player）
 * 头上持续粒子则根据 target 类型分别处理
 *
 * 不灭护盾通过 shielded 集合标记，由 ResurrectListener 监听致命伤害触发
 * 头顶持续粒子任务用 Map<UUID, BukkitTask> 跟踪，重复施加时取消旧任务
 *
 * 反馈仅播报给目标玩家，不做全服广播公告
 */
public class ResurrectSpell extends Spell {

    private final Magic plugin;
    /** 当前持有不灭护盾的实体 UUID 集合 */
    private final Set<UUID> shielded = new HashSet<>();
    /** 头顶粒子任务跟踪，重复施加时取消旧任务避免叠加 */
    private final Map<UUID, BukkitTask> auraTasks = new HashMap<>();

    public ResurrectSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "resurrect"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.resurrect", "✧ 不灭"));
    }

    @Override
    public boolean requireOp() { return false; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.resurrect", true);
    }

    @Override
    public com.magic.spell.visual.SpellVisual createVisual(Player caster, LivingEntity target) {
        return new com.magic.spell.visual.ResurrectVisual(plugin, caster, target);
    }

    /** 给 ResurrectListener 调用的查询接口 */
    public boolean hasShield(UUID uuid) {
        return shielded.contains(uuid);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        // v8：演出由 createVisual() 返回的 ResurrectVisual 完成（35 tick）。
        //     演出完成后本 cast() 被回调，直接施加不灭护盾。
        applyShield(target);
        caster.sendMessage(ChatColor.GOLD + "✧ 你对 " + target.getName() + " 施加了不灭护盾");
        if (target instanceof Player tp && !tp.equals(caster)) {
            tp.sendMessage(ChatColor.GOLD + "✧ 你获得了 " + caster.getName() + " 的不灭护盾");
        }
    }

    /**
     * 旧版内联演出（v8 之前）。保留为占位但不再被调用，ResurrectVisual 接管演出。
     */
    @SuppressWarnings("unused")
    private void playCircleAnimation(Player caster, LivingEntity target) {
        var center = target.getLocation().add(0, 0.5, 0);
        var world = target.getWorld();

        new BukkitRunnable() {
            int tick = 0;
            final int duration = 40;

            @Override
            public void run() {
                if (tick >= duration) {
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI * 2 / 10;
                        double x = center.getX() + Math.cos(a) * 1.5;
                        double z = center.getZ() + Math.sin(a) * 1.5;
                        var loc = new Location(world, x, center.getY(), z);
                        world.spawnParticle(Particle.EXPLOSION, loc, 1, 0, 0, 0, 0, null, true);
                    }
                    world.spawnParticle(Particle.EXPLOSION,
                        center.clone().add(0, 1, 0), 2, 0, 0, 0, 0, null, true);
                    caster.playSound(center, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.4f, 1.8f);

                    applyShield(target);

                    caster.sendMessage(ChatColor.GOLD + "✧ 你对 " + target.getName() + " 施加了不灭护盾");
                    if (target instanceof Player tp && !tp.equals(caster)) {
                        tp.sendMessage(ChatColor.GOLD + "✧ 你获得了 " + caster.getName() + " 的不灭护盾");
                    }
                    cancel();
                    return;
                }

                if (tick < 20) {
                    double angle = tick * Math.PI / 10;
                    for (int i = 0; i < 24; i++) {
                        double a = angle + i * Math.PI * 2 / 24;
                        double x = center.getX() + Math.cos(a) * 1.5;
                        double z = center.getZ() + Math.sin(a) * 1.5;
                        var loc = new Location(world, x, center.getY(), z);
                        world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.fromRGB(255, 215, 0), 1.0f), true);
                    }
                    for (int i = 0; i < 24; i++) {
                        double a = -angle + i * Math.PI * 2 / 24;
                        double x = center.getX() + Math.cos(a) * 1.0;
                        double z = center.getZ() + Math.sin(a) * 1.0;
                        var loc = new Location(world, x, center.getY(), z);
                        world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.fromRGB(255, 99, 71), 1.0f), true);
                    }
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING,
                        center.clone().add(0, 0.5, 0), 3, 0.2, 0.2, 0.2, 0.3, null, true);
                } else {
                    int localTick = tick - 20;
                    double height = localTick * 0.3;
                    double angle = localTick * Math.PI / 5;
                    for (int i = 0; i < 8; i++) {
                        double a = angle + i * Math.PI * 2 / 8;
                        double radius = 1.2 - localTick * 0.02;
                        double x = center.getX() + Math.cos(a) * radius;
                        double z = center.getZ() + Math.sin(a) * radius;
                        var loc = new Location(world, x, center.getY() + height, z);
                        world.spawnParticle(Particle.FLAME, loc, 1, 0, 0, 0, 0, null, true);
                    }
                    if (localTick % 4 == 0) {
                        world.spawnParticle(Particle.DUST,
                            center.clone().add(0, height + 1, 0), 3, 0.3, 0.3, 0.3, 0,
                            new Particle.DustOptions(Color.fromRGB(255, 215, 0), 1.5f), true);
                    }
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * 给目标附加不灭护盾（v20 一次性消耗品 / v21 死状态清理）。
     *
     * 设计：护盾从施加起**持续到触发**，不再有时限（10 分钟）到期。
     * 触发（onTrigger）由 ResurrectListener 在 EntityDamageEvent 检测到致命伤害时调用，
     * 通过 setCancelled(true) 取消伤害 + 从 shielded set 移除 + 取消粒子任务。
     *
     * v21 修复"对其他实体的一次性没有生效"：
     *   之前的清理条件只有 !target.isValid()，但 Bukkit 中 target 死亡（isDead=true）
     *   时 isValid() 仍然 true（死亡状态不等于 invalidate），导致：
     *   - 目标死亡后 auraTasks 继续每 10 tick 在尸体头顶 spawnParticle
     *   - 看起来护盾"没有消耗"，实际上是清理条件不充分
     *   修复：清理条件改为 isDead() || !isValid() —— target 死亡或卸载都清理护盾
     *
     * 边界：
     * - target 死亡：清理 shielded（一次性消耗品生效），不再 spawnParticle
     * - target 失效/下线：清理 shielded 和 auraTasks
     * - 玩家主动 /pluginmanager 卸载：cleanup() 清空所有
     */
    private void applyShield(LivingEntity target) {
        UUID uuid = target.getUniqueId();

        BukkitTask old = auraTasks.remove(uuid);
        if (old != null) old.cancel();

        shielded.add(uuid);

        // 一次性消耗品：粒子任务持续到触发或 target 死亡/失效，**不再有 duration 到期**
        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                // v21: 加 isDead() 检查——Bukkit 中 target 死亡时 isValid() 仍 true，
                //     之前会继续 spawnParticle 在尸体头顶，看起来"护盾没消耗"
                if (!shielded.contains(uuid) || target.isDead() || !target.isValid()) {
                    shielded.remove(uuid);
                    auraTasks.remove(uuid);
                    cancel();
                    return;
                }
                var head = target.getLocation().add(0, 2.5, 0);
                target.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                    head, 2, 0.2, 0.2, 0.2, 0.1, null, true);
            }
        }.runTaskTimer(plugin, 0L, 10L);

        auraTasks.put(uuid, task);
    }

    /**
     * 不灭触发时的演出（仅 Player 触发，因为致命伤害事件只发给玩家）
     */
    public void onTrigger(Player target) {
        UUID uuid = target.getUniqueId();
        shielded.remove(uuid);

        BukkitTask aura = auraTasks.remove(uuid);
        if (aura != null) aura.cancel();

        target.setHealth(target.getMaxHealth());
        target.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 4));
        target.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 1));
        target.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 1));

        var loc = target.getLocation().add(0, 1, 0);
        var world = target.getWorld();

        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 40;
            double r = 2.0;
            double x = loc.getX() + Math.cos(a) * r;
            double z = loc.getZ() + Math.sin(a) * r;
            world.spawnParticle(Particle.FLAME, new Location(world, x, loc.getY(), z),
                2, 0, 0, 0, 0.05, null, true);
        }

        for (int i = 0; i < 30; i++) {
            double y = loc.getY() + i * 0.2;
            world.spawnParticle(Particle.TOTEM_OF_UNDYING,
                new Location(world, loc.getX(), y, loc.getZ()),
                1, 0, 0, 0, 0, null, true);
        }

        for (int i = 0; i < 20; i++) {
            world.spawnParticle(Particle.SOUL_FIRE_FLAME,
                target.getLocation().add(0, 2.5, 0),
                1, 0.3, 0.3, 0.3, 0.02, null, true);
        }

        target.playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.8f);
        target.playSound(loc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.4f);

        target.sendTitle("§6§l不灭触发", "§c+ §a♥ §eFULL", 5, 40, 10);
    }

    /**
     * v22: 非玩家实体（怪物/动物）不灭触发时的简化清理。
     *
     * 与 onTrigger(Player) 的区别：
     * - 不调用 setHealth(MaxHp) —— Mob 死亡在 Bukkit 中比较复杂，回血和不死是分离的事件；
     * - 不加 PotionEffect（RESISTANCE/STRENGTH/SPEED）——Mob 加 PotionEffect 不是设计意图；
     * - 不发 Title —— Mob 没有客户端 UI；
     * - 仍然取消 aura 任务 + 移除 shielded + 渲染简化粒子（圣光爆发 + TOTEM）。
     *
     * 关键：清理 shielded + auraTasks 让护盾真正消耗（一次性消耗品对 Mob 也生效）。
     */
    public void onTriggerMob(LivingEntity target) {
        UUID uuid = target.getUniqueId();
        shielded.remove(uuid);

        BukkitTask aura = auraTasks.remove(uuid);
        if (aura != null) aura.cancel();

        var loc = target.getLocation().add(0, 1, 0);
        var world = target.getWorld();

        // 简化的圣光爆发（10 个粒子环绕 + 30 颗 TOTEM 上涌）
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI * 2 / 20;
            double r = 1.5;
            double x = loc.getX() + Math.cos(a) * r;
            double z = loc.getZ() + Math.sin(a) * r;
            world.spawnParticle(Particle.FLAME, new Location(world, x, loc.getY(), z),
                1, 0, 0, 0, 0.05, null, true);
        }
        for (int i = 0; i < 15; i++) {
            double y = loc.getY() + i * 0.3;
            world.spawnParticle(Particle.TOTEM_OF_UNDYING,
                new Location(world, loc.getX(), y, loc.getZ()),
                1, 0, 0, 0, 0, null, true);
        }

        world.playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 0.8f, 0.8f);
    }

    /** 插件 disable 时调用，清理所有任务 */
    public void cleanup() {
        for (BukkitTask task : auraTasks.values()) {
            task.cancel();
        }
        auraTasks.clear();
        shielded.clear();
    }
}