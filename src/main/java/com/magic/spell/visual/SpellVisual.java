package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * 魔法阵特效基类（v14 瘦身版）。
 *
 * v14 设计原则：基类只提供"画笔"和"画布"，不提供"成品画"。
 * - drawLine / drawCircle / drawStar / drawPolygon / drawRadialSpokes：基础几何图元
 * - blend / pulse：颜色与时间工具
 * - play / stop：演出生命周期
 *
 * 每个 visual 子类自己决定几何 + 动画 + 粒子组合 + 配色。
 * v8/v9 留下的 renderSkyDome/renderGroundRune/renderTargetNimbus/renderHeadPillar/drawPrism
 * 通用模板被移除——它们导致所有 spell 法阵看起来都一样。
 */
public abstract class SpellVisual {

    protected final Plugin plugin;
    protected final Player caster;
    protected final int totalTicks;

    private BukkitRunnable task;
    private Runnable onComplete;

    protected SpellVisual(Plugin plugin, Player caster, int totalTicks) {
        this.plugin = plugin;
        this.caster = caster;
        this.totalTicks = Math.max(1, totalTicks);
    }

    /** 子类覆写：在指定 tick 渲染本帧的魔法阵。phase 是 0..1 的进度。 */
    protected abstract void render(int tick, double phase);

    /** 子类覆写：演出开始前一次性预热（如开屏闪光） */
    protected void onStart() {}

    /** 子类覆写：演出结束收尾（如最终爆裂）。 */
    protected void onFinish() {}

    /**
     * 启动魔法阵演出（异步 BukkitRunnable），不可重复启动。
     * @param onComplete 演出完成回调（在主线程的 BukkitRunnable 内触发）
     */
    public final void play(Runnable onComplete) {
        this.onComplete = onComplete;
        onStart();
        task = new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                if (caster == null || !caster.isOnline()) { finish(); return; }
                double phase = (double) tick / totalTicks;
                render(tick, phase);
                tick++;
                if (tick > totalTicks) {
                    finish();
                }
            }
        };
        task.runTaskTimer(plugin, 0L, 1L);
    }

    /** 取消演出（用于 plugin 关闭 / 玩家离线） */
    public void stop() {
        if (task != null) { task.cancel(); task = null; }
        onComplete = null;
    }

    private void finish() {
        onFinish();
        Runnable cb = onComplete;
        onComplete = null;
        if (task != null) { task.cancel(); task = null; }
        if (cb != null) cb.run();
    }

    // ========== 颜色与时间工具 ==========

    /** 颜色线性插值：t=0 -> a, t=1 -> b */
    protected static Color blend(Color a, Color b, double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t);
        int g = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl= (int) Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t);
        return Color.fromRGB(r, g, bl);
    }

    /** 脉动强度：返回 0..1，按 sin 振荡，period=每多少 tick 走完一周期 */
    protected static double pulse(int tick, double period) {
        return 0.5 + 0.5 * Math.sin(2.0 * Math.PI * tick / period);
    }

    // ========== 基础图元 ==========

    /** 从 from 到 to 画一条 segments 段的 DUST 直线 */
    protected void drawLine(Location from, Location to, int segments, Color color, float size) {
        if (segments < 1) segments = 1;
        World w = from.getWorld();
        double dx = (to.getX() - from.getX()) / segments;
        double dy = (to.getY() - from.getY()) / segments;
        double dz = (to.getZ() - from.getZ()) / segments;
        var dust = new Particle.DustOptions(color, size);
        for (int i = 0; i <= segments; i++) {
            w.spawnParticle(Particle.DUST,
                from.getX() + dx * i, from.getY() + dy * i, from.getZ() + dz * i,
                1, 0, 0, 0, 0, dust, true);
        }
    }

    /** 在 center 周围画一个 points 边的圆，radius 半径，phaseOffset 控制旋转偏移 */
    protected void drawCircle(Location center, double radius, int points, Color color, float size, double phaseOffset) {
        if (points < 3) points = 3;
        World w = center.getWorld();
        var dust = new Particle.DustOptions(color, size);
        for (int i = 0; i < points; i++) {
            double theta = 2.0 * Math.PI * i / points + phaseOffset;
            double x = center.getX() + radius * Math.cos(theta);
            double z = center.getZ() + radius * Math.sin(theta);
            w.spawnParticle(Particle.DUST, x, center.getY(), z, 1, 0, 0, 0, 0, dust, true);
        }
    }

    /** 在 center 周围画一个 n 角的星芒（每顶点直接连线），radius 是外接圆半径 */
    protected void drawStar(Location center, double radius, int points, Color color, float size) {
        if (points < 3) points = 3;
        World w = center.getWorld();
        var dust = new Particle.DustOptions(color, size);
        // 顶点
        double[] xs = new double[points];
        double[] zs = new double[points];
        for (int i = 0; i < points; i++) {
            double theta = 2.0 * Math.PI * i / points;
            xs[i] = radius * Math.cos(theta);
            zs[i] = radius * Math.sin(theta);
            w.spawnParticle(Particle.DUST,
                center.getX() + xs[i], center.getY(), center.getZ() + zs[i],
                1, 0, 0, 0, 0, dust, true);
        }
        // 顶点直接连线（不绕过中心）
        for (int i = 0; i < points; i++) {
            int j = (i + 1) % points;
            var p1 = new Location(w, center.getX() + xs[i], center.getY(), center.getZ() + zs[i]);
            var p2 = new Location(w, center.getX() + xs[j], center.getY(), center.getZ() + zs[j]);
            drawLine(p1, p2, 8, color, size * 0.9f);
        }
    }

    /** 在 center 周围画一个 n 边的多边形（顶点连线闭合），radius 是外接圆半径 */
    protected void drawPolygon(Location center, double radius, int sides, Color color, float size) {
        if (sides < 3) sides = 3;
        World w = center.getWorld();
        var dust = new Particle.DustOptions(color, size);
        double[] xs = new double[sides];
        double[] zs = new double[sides];
        for (int i = 0; i < sides; i++) {
            double theta = 2.0 * Math.PI * i / sides;
            xs[i] = radius * Math.cos(theta);
            zs[i] = radius * Math.sin(theta);
            w.spawnParticle(Particle.DUST,
                center.getX() + xs[i], center.getY(), center.getZ() + zs[i],
                1, 0, 0, 0, 0, dust, true);
        }
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            var p1 = new Location(w, center.getX() + xs[i], center.getY(), center.getZ() + zs[i]);
            var p2 = new Location(w, center.getX() + xs[j], center.getY(), center.getZ() + zs[j]);
            drawLine(p1, p2, 8, color, size * 0.9f);
        }
    }

    /** 从 center 向外画 n 条径向射线（每条 segments 段），rotationAngle 控制整体旋转 */
    protected void drawRadialSpokes(Location center, double radius, int spokes, Color color, float size, int segmentsPerSpoke, double rotationAngle) {
        World w = center.getWorld();
        for (int i = 0; i < spokes; i++) {
            double theta = 2.0 * Math.PI * i / spokes + rotationAngle;
            var tip = new Location(w, center.getX() + radius * Math.cos(theta), center.getY(), center.getZ() + radius * Math.sin(theta));
            drawLine(center, tip, segmentsPerSpoke, color, size);
        }
    }
}
