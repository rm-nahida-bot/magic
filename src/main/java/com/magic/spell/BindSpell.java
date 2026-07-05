package com.magic.spell;

import com.magic.Magic;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 禁锢 (Bind) - Vinculum
 * 效果：目标（任意 LivingEntity：玩家/动物/怪物）被困在原地
 *       玩家：缓慢IV + 挖掘疲劳IV + 失明 + 抗性提升V + 强制传送
 *       生物：缓慢255 + 挖掘疲劳IV + 抗性提升V + 虚弱255 + 关闭AI
 * 阵法：八角封印阵 + 内圈六芒星 + 中心菱形
 *
 * v3：通用化为任意 LivingEntity
 */
public class BindSpell extends Spell {

    private final Magic plugin;
    private final Map<UUID, BukkitTask> bindTasks = new HashMap<>();
    private final Map<UUID, Location> bindLocations = new HashMap<>();
    private final Map<UUID, Boolean> bindWasAI = new HashMap<>();
    private long bindParticleTick = 0;

    public BindSpell(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() { return "bind"; }

    @Override
    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("spell-display-names.bind", "⛓ 禁锢"));
    }

    @Override
    public boolean requireOp() { return true; }

    @Override
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("spells.bind", true);
    }

    @Override
    public com.magic.spell.visual.SpellVisual createVisual(Player caster, LivingEntity target) {
        return new com.magic.spell.visual.BindVisual(plugin, caster, target);
    }

    @Override
    public void cast(Player caster, LivingEntity target) {
        // v15: 允许禁锢自己（cast 自己 = 自己）——浅色反馈
        if (target.isDead()) {
            caster.sendMessage(ChatColor.RED + "✦ 目标已死亡");
            return;
        }
        UUID tid = target.getUniqueId();
        if (bindTasks.containsKey(tid)) {
            caster.sendMessage(ChatColor.RED + "✦ 目标已经被禁锢了");
            return;
        }

        int duration = plugin.getConfig().getInt("bind-duration-seconds", 60);
        Location initialLoc = target.getLocation().clone();
        bindLocations.put(tid, initialLoc);

        boolean wasAI = false;
        if (target instanceof Mob mob) {
            wasAI = mob.hasAI();
            mob.setAI(false);
            if (mob.getTarget() != null) mob.setTarget(null);
            bindWasAI.put(tid, wasAI);
        }

        // v8：演出由 SpellManager 调 createVisual() 完成（BindVisual 25 tick），
        //     演出完成后本 cast() 被回调。applyBindEffects + startBindTask 直接同步执行。
        if (!target.isValid() || target.isDead()) {
            bindTasks.remove(tid);
            bindLocations.remove(tid);
            bindWasAI.remove(tid);
            return;
        }
        applyBindEffects(target, duration);
        if (target instanceof Player tp) {
            tp.sendTitle("", ChatColor.DARK_RED + "" + ChatColor.BOLD + "你被禁锢了", 5, 40, 10);
        }
        startBindTask(target, duration);

        caster.sendMessage(ChatColor.DARK_GRAY + "✦ 你禁锢了 " + describe(target) + " (" + duration + "秒)");
        if (target instanceof Player tp) {
            tp.sendMessage(ChatColor.DARK_RED + "✦ 你被 " + caster.getName() + " 禁锢了");
        }
    }

    private String describe(LivingEntity e) {
        if (e instanceof Player p) return p.getName();
        return e.getType().name().toLowerCase().replace('_', ' ');
    }

    private void applyBindEffects(LivingEntity target, int duration) {
        int ticks = duration * 20;
        if (target instanceof Player p) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, ticks, 4));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 3));
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 200, 0));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, ticks, 4));
        } else {
            // 255 级基本锁死移动（向上取整 = 实际减速到几乎为 0）
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 255, false, false));
            target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, ticks, 4, false, false));
            target.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, ticks, 4, false, false));
            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, ticks, 255, false, false));
        }
    }

    private void startBindTask(LivingEntity target, int duration) {
        UUID tid = target.getUniqueId();
        Location initialLoc = bindLocations.get(tid);

        BukkitTask task = new BukkitRunnable() {
            int ticksLeft = duration * 20;
            int countdown = duration;
            int tickCounter = 0;

            @Override
            public void run() {
                if (!target.isValid() || target.isDead()) {
                    cleanup(target);
                    cancel();
                    return;
                }
                // 玩家: 强制传送回原点(半径 2 内)
                if (target instanceof Player p && initialLoc != null
                        && p.getLocation().getWorld().equals(initialLoc.getWorld())
                        && p.getLocation().distance(initialLoc) > 2.0) {
                    p.teleport(initialLoc);
                }
                spawnBindParticles(target);

                // 玩家 action bar 倒计时
                if (target instanceof Player p && tickCounter % 20 == 0 && countdown > 0) {
                    p.sendActionBar(ChatColor.DARK_RED + "⛓ 禁锢倒计时: " + countdown + "s");
                    countdown--;
                }
                // 生物每 5 tick 重新压制 AI(部分插件会恢复)
                if (target instanceof Mob mob && tickCounter % 5 == 0) {
                    mob.setAI(false);
                    if (mob.getTarget() != null) mob.setTarget(null);
                }
                tickCounter++;
                ticksLeft--;
                if (ticksLeft <= 0) {
                    release(target);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);

        bindTasks.put(tid, task);
    }

    private void spawnCastParticles(LivingEntity target) {
        var center = target.getLocation().add(0, 0.1, 0);
        Color silver = Color.fromRGB(200, 200, 200);
        Color darkRed = Color.fromRGB(139, 0, 0);

        double radius = 2.0;
        for (int i = 0; i < 8; i++) {
            double angle = 2 * Math.PI * i / 8;
            double x = radius * Math.cos(angle);
            double z = radius * Math.sin(angle);
            var p = new Location(center.getWorld(),
                center.getX() + x, center.getY(), center.getZ() + z);
            center.getWorld().spawnParticle(Particle.DUST, p, 3, 0, 0, 0, 0,
                new Particle.DustOptions(silver, 1.2f), true);
        }
        for (int i = 0; i < 6; i++) {
            double angle = 2 * Math.PI * i / 6 + Math.PI / 6;
            double x = 1.0 * Math.cos(angle);
            double z = 1.0 * Math.sin(angle);
            var p = new Location(center.getWorld(),
                center.getX() + x, center.getY(), center.getZ() + z);
            center.getWorld().spawnParticle(Particle.DUST, p, 3, 0, 0, 0, 0,
                new Particle.DustOptions(darkRed, 1.0f), true);
        }
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4 + Math.PI / 2 * i;
            double x = 0.3 * Math.cos(angle);
            double z = 0.3 * Math.sin(angle);
            var p = center.clone().add(x, 0.5, z);
            center.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, p, 1, 0, 0, 0, 0, null, true);
        }
    }

    private void drawLine(Location from, Location to, int segments, Color color, float size) {
        if (segments <= 0) segments = 1;
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            var loc = new Location(from.getWorld(),
                from.getX() + dx * t,
                from.getY() + dy * t,
                from.getZ() + dz * t);
            loc.getWorld().spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(color, size), true);
        }
    }

    private void drawCircle(Location center, double radius, int points, Color color, float size) {
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            var loc = new Location(center.getWorld(),
                center.getX() + radius * Math.cos(angle),
                center.getY(),
                center.getZ() + radius * Math.sin(angle));
            loc.getWorld().spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(color, size), true);
        }
    }

    private Color blend(Color a, Color b, double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t);
        int g = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int b2 = (int) Math.round(a.getBlue() + (b.getBlue()  - a.getBlue())   * t);
        return Color.fromRGB(r, g, b2);
    }

    // ===== 主渲染入口 =====
    private void spawnBindParticles(LivingEntity target) {
        var base = target.getLocation().add(0, 0.1, 0);
        var world = base.getWorld();
        long tick = bindParticleTick++;
        double rot = tick * 0.05;
        double rot2 = -tick * 0.03;

        // 主题色：暗红 + 深红 + 紫红 + 暗金高光
        var darkRed   = Color.fromRGB(120, 0, 0);
        var deepRed   = Color.fromRGB(80, 0, 0);
        var crimson   = Color.fromRGB(180, 30, 30);
        var purpleRed = Color.fromRGB(80, 0, 40);
        var goldDark  = Color.fromRGB(180, 130, 30);
        var baseColor = Color.fromRGB(60, 0, 0);

        // 脉动 0.55 ~ 1.0
        double pulse = 0.7 + 0.3 * Math.sin(tick * 0.4);

        // ===== Layer 0 (每 tick) : 头顶光柱 + 中心主粒子 + 双向螺旋 =====
        // 头顶 5 颗 SOUL_FIRE_FLAME
        for (int i = 0; i < 5; i++) {
            double yOff = 1.5 + i * 0.3;
            var loc = target.getLocation().add(0, yOff, 0);
            world.spawnParticle(Particle.SOUL_FIRE_FLAME, loc, 1, 0.02, 0.05, 0.02, 0, null, true);
        }
        // 中心聚能 (3 颗 DAMAGE_INDICATOR 绕轴 + 1 颗 SOUL_FIRE_FLAME 主粒子)
        for (int i = 0; i < 3; i++) {
            double angle = 2 * Math.PI * i / 3 + tick * 0.3;
            var loc = base.clone().add(Math.cos(angle) * 0.25, 0.5, Math.sin(angle) * 0.25);
            world.spawnParticle(Particle.DAMAGE_INDICATOR, loc, 1, 0, 0, 0, 0, null, true);
        }
        world.spawnParticle(Particle.SOUL_FIRE_FLAME,
            base.clone().add(0, 0.5, 0), 1, 0, 0, 0, 0, null, true);

        // 上升螺旋 (地->天)
        double sa1 = tick * 0.4;
        double sr1 = 0.5 + (tick % 20) * 0.05;
        double sy1 = ((tick % 16) / 16.0) * 2.0;
        world.spawnParticle(Particle.DUST,
            base.clone().add(Math.cos(sa1) * sr1, sy1, Math.sin(sa1) * sr1),
            1, 0, 0, 0, 0, new Particle.DustOptions(darkRed, 0.6f), true);
        // 反向螺旋 (天->地)
        double sa2 = -tick * 0.5 + Math.PI;
        world.spawnParticle(Particle.DUST,
            base.clone().add(Math.cos(sa2) * sr1, sy1, Math.sin(sa2) * sr1),
            1, 0, 0, 0, 0, new Particle.DustOptions(crimson, 0.6f), true);

        // 底部烟雾 (每 3 tick)
        if (tick % 3 == 0) {
            for (int i = 0; i < 4; i++) {
                double angle = Math.PI / 4 + Math.PI / 2 * i + tick * 0.02;
                var loc = base.clone().add(Math.cos(angle) * 1.0, 0.05, Math.sin(angle) * 1.0);
                world.spawnParticle(Particle.SMOKE, loc, 1, 0.02, 0.05, 0.02, 0.02, null, true);
            }
        }

        // ===== 重粒子层 (每 5 tick 跑一次主阵法) =====
        if (tick % 5 != 0) return;

        // ===== Layer 1: 底座三层同心圆 (24+16+8) =====
        for (int i = 0; i < 24; i++) {
            double angle = 2 * Math.PI * i / 24 + rot;
            var loc = new Location(world,
                base.getX() + 2.5 * Math.cos(angle), base.getY(), base.getZ() + 2.5 * Math.sin(angle));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(darkRed, (float)(0.9 + 0.4 * pulse)), true);
        }
        for (int i = 0; i < 16; i++) {
            double angle = 2 * Math.PI * i / 16 + rot2;
            var loc = new Location(world,
                base.getX() + 1.5 * Math.cos(angle), base.getY(), base.getZ() + 1.5 * Math.sin(angle));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(deepRed, (float)(1.0 * pulse)), true);
        }
        for (int i = 0; i < 8; i++) {
            double angle = 2 * Math.PI * i / 8 + rot * 1.5;
            var loc = new Location(world,
                base.getX() + 0.6 * Math.cos(angle), base.getY(), base.getZ() + 0.6 * Math.sin(angle));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(crimson, (float)(1.3 * pulse)), true);
        }

        // ===== Layer 2: drawPrism 五部分 (3 棱柱: 底三角/顶三角/3 边/3 竖棱/24 中环/18 顶环) =====
        // 棱柱参数
        double prismR = 1.2;
        double prismH = 1.6;
        double prismAngleOffset = tick * 0.02;
        double yBase = base.getY() + 0.05;
        double yTop  = yBase + prismH;
        // 3 顶点在地面 yBase
        Location[] bottom = new Location[3];
        Location[] top    = new Location[3];
        for (int i = 0; i < 3; i++) {
            double angle = 2 * Math.PI * i / 3 + prismAngleOffset;
            double cx = base.getX() + prismR * Math.cos(angle);
            double cz = base.getZ() + prismR * Math.sin(angle);
            bottom[i] = new Location(world, cx, yBase, cz);
            top[i]    = new Location(world, cx, yTop,  cz);
            // 顶点大 DUST
            world.spawnParticle(Particle.DUST, bottom[i], 2, 0, 0, 0, 0,
                new Particle.DustOptions(crimson, 1.3f), true);
            world.spawnParticle(Particle.DUST, top[i], 2, 0, 0, 0, 0,
                new Particle.DustOptions(goldDark, 1.1f), true);
        }
        // 底/顶三角形 (3 边, 每边 12 段)
        for (int i = 0; i < 3; i++) {
            int next = (i + 1) % 3;
            drawLine(bottom[i], bottom[next], 12, crimson, 0.9f);
            drawLine(top[i],    top[next],    12, goldDark, 0.9f);
            // 3 竖棱
            drawLine(bottom[i], top[i], 12, darkRed, 0.7f);
        }
        // 中环 (半径 × 0.65, 24 点, 高度 yBase + 0.3)
        for (int i = 0; i < 24; i++) {
            double angle = 2 * Math.PI * i / 24 + tick * 0.05;
            var loc = new Location(world,
                base.getX() + prismR * 0.65 * Math.cos(angle),
                yBase + 0.3,
                base.getZ() + prismR * 0.65 * Math.sin(angle));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(purpleRed, 0.6f), true);
        }
        // 顶环 (半径 × 0.3, 18 点, yTop)
        for (int i = 0; i < 18; i++) {
            double angle = 2 * Math.PI * i / 18 + tick * 0.08;
            var loc = new Location(world,
                base.getX() + prismR * 0.3 * Math.cos(angle),
                yTop,
                base.getZ() + prismR * 0.3 * Math.sin(angle));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(blend(crimson, goldDark, 0.5), 0.7f), true);
        }

        // ===== Layer 3: renderSkyDome (80 角 × 3 圈 = 240 粒) =====
        double phase = tick / 40.0;
        double domeR = 3.2 * (0.85 + 0.15 * Math.sin(phase * 0.3));
        for (int i = 0; i < 80; i++) {
            double a = 2 * Math.PI * i / 80 + tick * 0.02;
            for (int k = 0; k < 3; k++) {
                double yOff = 0.6 + k * 0.7;
                var loc = new Location(world,
                    base.getX() + domeR * Math.cos(a),
                    base.getY() + yOff,
                    base.getZ() + domeR * Math.sin(a));
                Color col = blend(baseColor, darkRed, k / 2.0);
                float size = (float) ((1.4 - k * 0.3) * (0.5 + 0.5 * phase / 40.0));
                world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(col, size), true);
            }
        }

        // ===== Layer 4: renderGroundRune (6 芒星 + 24 子粒 + 3 角 + 中心) =====
        double runeR = 2.2;
        // 6 顶点大星 (DAMAGE_INDICATOR)
        for (int i = 0; i < 6; i++) {
            double a = 2 * Math.PI * i / 6 + rot;
            var loc = new Location(world,
                base.getX() + runeR * Math.cos(a), base.getY() + 0.1, base.getZ() + runeR * Math.sin(a));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(goldDark, (float)(1.4 * pulse)), true);
        }
        // 6 顶点 × 4 子粒子 (复合星)
        for (int i = 0; i < 6; i++) {
            double a = 2 * Math.PI * i / 6 + rot * 0.5;
            double subR = runeR * 0.55;
            for (int j = 0; j < 4; j++) {
                double b = 2 * Math.PI * j / 4 + rot;
                var loc = new Location(world,
                    base.getX() + subR * Math.cos(a) + 0.3 * Math.cos(b),
                    base.getY() + 0.12,
                    base.getZ() + subR * Math.sin(a) + 0.3 * Math.sin(b));
                world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(crimson, (float)(0.8 * pulse)), true);
            }
        }
        // 3 角三角 (白金光)
        for (int i = 0; i < 3; i++) {
            double a = 2 * Math.PI * i / 3 + Math.PI / 2 + rot * 0.7;
            var loc = new Location(world,
                base.getX() + 1.5 * Math.cos(a), base.getY() + 0.08, base.getZ() + 1.5 * Math.sin(a));
            world.spawnParticle(Particle.DUST, loc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(goldDark, (float)(1.0 * pulse)), true);
        }
        // 中心 GOLD 大粒子
        world.spawnParticle(Particle.DUST, base.clone().add(0, 0.2, 0), 1, 0, 0, 0, 0,
            new Particle.DustOptions(goldDark, 1.4f), true);

        // ===== Layer 5: 五芒星连线 (5 顶 × 6 段) =====
        for (int i = 0; i < 5; i++) {
            double a1 = 2 * Math.PI * i / 5 - Math.PI / 2 + rot;
            double a2 = 2 * Math.PI * ((i + 2) % 5) / 5 - Math.PI / 2 + rot;
            double x1 = Math.cos(a1) * 1.8, z1 = Math.sin(a1) * 1.8;
            double x2 = Math.cos(a2) * 0.7, z2 = Math.sin(a2) * 0.7;
            drawLine(
                new Location(world, base.getX() + x1, base.getY() + 0.07, base.getZ() + z1),
                new Location(world, base.getX() + x2, base.getY() + 0.07, base.getZ() + z2),
                6, deepRed, 0.6f);
        }

        // ===== Layer 6: 4 角 + 4 中 脉动符文点 (ENTITY_EFFECT) =====
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i + rot;
            var loc = new Location(world,
                base.getX() + 1.2 * Math.cos(a), base.getY() + 0.15, base.getZ() + 1.2 * Math.sin(a));
            int rr = (int)(120 + 80 * pulse);
            world.spawnParticle(Particle.ENTITY_EFFECT, loc, 1, 0, 0, 0, 0,
                Color.fromRGB(Math.min(255, rr), 0, 0), true);
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + rot2;
            var loc = new Location(world,
                base.getX() + 2.5 * Math.cos(a), base.getY() + 0.1, base.getZ() + 2.5 * Math.sin(a));
            world.spawnParticle(Particle.ENTITY_EFFECT, loc, 1, 0, 0, 0, 0, deepRed, true);
        }

        // ===== Layer 7: 6 链环绕 (类似 v7.1.0 时钟塔 12 链,这里用 6 链) =====
        for (int i = 0; i < 6; i++) {
            double a = 2 * Math.PI * i / 6 + tick * 0.15;
            var chainLoc = new Location(world,
                base.getX() + 1.8 * Math.cos(a),
                base.getY() + 1.0,
                base.getZ() + 1.8 * Math.sin(a));
            // 锁链节点 DUST
            world.spawnParticle(Particle.DUST, chainLoc, 1, 0, 0, 0, 0,
                new Particle.DustOptions(goldDark, 0.8f), true);
            // 链尾上抛
            var chainTail = chainLoc.clone().add(0, 0.4, 0);
            world.spawnParticle(Particle.DUST, chainTail, 1, 0, 0, 0, 0,
                new Particle.DustOptions(darkRed, 0.5f), true);
        }
    }

    public void release(LivingEntity target) {
        UUID tid = target.getUniqueId();
        BukkitTask task = bindTasks.remove(tid);
        if (task != null) task.cancel();
        bindLocations.remove(tid);

        // 还原生物 AI
        if (target instanceof Mob mob && bindWasAI.containsKey(tid)) {
            mob.setAI(bindWasAI.get(tid));
        }
        bindWasAI.remove(tid);

        // 清理效果(对所有 LivingEntity 都安全)
        target.removePotionEffect(PotionEffectType.MINING_FATIGUE);
        target.removePotionEffect(PotionEffectType.SLOWNESS);
        target.removePotionEffect(PotionEffectType.WEAKNESS);
        if (target instanceof Player) {
            target.removePotionEffect(PotionEffectType.BLINDNESS);
            target.removePotionEffect(PotionEffectType.RESISTANCE);
        }

        var center = target.getLocation().add(0, 0.5, 0);
        target.getWorld().spawnParticle(Particle.EXPLOSION, center, 1, 0, 0, 0, 0, null, true);
        for (int i = 0; i < 10; i++) {
            double angle = Math.random() * Math.PI * 2;
            double r = Math.random() * 1.5;
            var loc = center.clone().add(Math.cos(angle)*r, Math.random()*1.5, Math.sin(angle)*r);
            target.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 1, 0, 0, 0, 0.2, null, true);
        }
        for (int i = 0; i < 5; i++) {
            target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, center, 1, 0.5, 0.5, 0.5, 0, null, true);
        }
        if (target instanceof Player p) {
            // 移除"你被解除了禁锢" title（v15: 浅色反馈不需要这个提示）
        }
    }

    public void cleanup(LivingEntity target) {
        UUID tid = target.getUniqueId();
        BukkitTask task = bindTasks.remove(tid);
        if (task != null) task.cancel();
        bindLocations.remove(tid);
        if (target instanceof Mob mob && bindWasAI.containsKey(tid)) {
            mob.setAI(bindWasAI.get(tid));
        }
        bindWasAI.remove(tid);
        target.removePotionEffect(PotionEffectType.MINING_FATIGUE);
        target.removePotionEffect(PotionEffectType.SLOWNESS);
        target.removePotionEffect(PotionEffectType.WEAKNESS);
        if (target instanceof Player) {
            target.removePotionEffect(PotionEffectType.BLINDNESS);
            target.removePotionEffect(PotionEffectType.RESISTANCE);
        }
    }

    public void cleanupAll() {
        bindTasks.values().forEach(BukkitTask::cancel);
        bindTasks.clear();
        bindLocations.clear();
        bindWasAI.clear();
    }
}
