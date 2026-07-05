package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔法阵特效基类（v15 大幅扩展版）。
 *
 * v15 设计原则：基类提供"画笔+画布+v3 新工具"。
 * - 基础几何：drawLine / drawCircle / drawStar / drawPolygon / drawRadialSpokes
 * - 颜色时间：blend / pulse
 * - 生命周期：play / stop / onStart / onFinish / render
 * - v3 新工具：renderShockwave / renderGroundCracks / renderMultiSkyDome / renderPillar
 *
 * v3 新工具按"震撼增强"需求设计，对标 PrismShow v8.0 招牌元素：
 * - renderShockwave: 4 层冲击波（白→红+青延迟）
 * - renderGroundCracks: 36 条裂纹（PrismShow 同款）
 * - renderMultiSkyDome: 3+ 层穹顶
 * - renderPillar: 高耸光柱（垂直+螺旋）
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

    // ========== v3 新工具方法（震撼增强版） ==========

    /**
     * 多层冲击波（白→红+青延迟）。
     * 在 impact 位置画 layers 层从 0 到 maxRadius 的扩散圆环，tickProgress 是 0..1 的当前进度。
     * colors 数组按层分配颜色（layers 应 == colors.length，否则忽略多余层）。
     * 每层在 maxRadius * (tickProgress - i * 0.1) 处出现（i 是层索引）。
     *
     * @param impact       冲击波中心
     * @param layers       层数（推荐 3-4）
     * @param maxRadius    最大半径（推荐 6-20）
     * @param tickProgress 当前进度 0..1
     * @param colors       每层颜色
     */
    protected void renderShockwave(Location impact, int layers, double maxRadius, double tickProgress, Color[] colors) {
        if (layers < 1 || colors == null || colors.length == 0) return;
        World w = impact.getWorld();
        int pointsPerRing = 64; // 每环粒子数（密集感）
        for (int layer = 0; layer < layers; layer++) {
            // 每层延迟 0.1 进度（白→红+青延迟效果）
            double layerProgress = tickProgress - layer * 0.1;
            if (layerProgress < 0.0 || layerProgress > 1.0) continue;
            double radius = maxRadius * layerProgress;
            if (radius < 0.05) continue;
            Color c = colors[Math.min(layer, colors.length - 1)];
            // 每环粒数随半径微调，保证视觉密度
            int points = pointsPerRing + layer * 16;
            var dust = new Particle.DustOptions(c, 1.0f + layer * 0.1f);
            for (int i = 0; i < points; i++) {
                double theta = 2.0 * Math.PI * i / points;
                double x = impact.getX() + radius * Math.cos(theta);
                double z = impact.getZ() + radius * Math.sin(theta);
                w.spawnParticle(Particle.DUST, x, impact.getY() + 0.05, z, 1, 0, 0, 0, 0, dust, true);
            }
        }
    }

    /**
     * 地面裂纹（PrismShow 同款）。
     * 在 center 周围生成 crackCount 条裂纹，每条 segments 段、长度 maxRadius。
     * 每条裂纹随机起点角度和偏移（确定性随机：基于 crackIdx 的伪随机）。
     *
     * @param center      裂纹中心
     * @param crackCount  裂纹数量（推荐 36）
     * @param segments    每条段数（推荐 30）
     * @param maxRadius   最大长度（推荐 8-12）
     * @param visibility  0..1 透明度（影响密度/可见性）
     * @param color       裂纹颜色
     * @param size        粒子大小
     */
    protected void renderGroundCracks(Location center, int crackCount, int segments, double maxRadius, double visibility, Color color, float size) {
        if (crackCount < 1 || segments < 1 || visibility <= 0.0) return;
        World w = center.getWorld();
        List<double[]> crackData = generateCrackData(crackCount, maxRadius);
        var dust = new Particle.DustOptions(color, size);
        // visibility 控制可见粒子比例
        double visThreshold = 1.0 - visibility;
        for (int crackIdx = 0; crackIdx < crackData.size(); crackIdx++) {
            double[] data = crackData.get(crackIdx);
            double baseAngle = data[0];
            double lengthScale = data[1];
            double jitterX = data[2];
            double jitterZ = data[3];
            for (int seg = 0; seg < segments; seg++) {
                // visibility 越小，可见粒子越稀疏
                if (Math.random() < visThreshold) continue;
                double t = (double) seg / segments;
                // 沿径向延伸 + 随机抖动（裂纹分支感）
                double r = maxRadius * lengthScale * t;
                // 角度逐渐偏移模拟裂纹走向
                double angle = baseAngle + t * (jitterX * 0.3);
                double x = center.getX() + r * Math.cos(angle) + jitterX * t * 0.5;
                double z = center.getZ() + r * Math.sin(angle) + jitterZ * t * 0.5;
                w.spawnParticle(Particle.DUST, x, center.getY() + 0.02, z, 1, 0, 0, 0, 0, dust, true);
            }
        }
    }

    /**
     * 预生成裂纹数据（角度、长度、抖动）。
     * 确定性算法：每次调用对相同输入产生相同的裂纹布局（视觉一致性）。
     */
    private List<double[]> generateCrackData(int crackCount, double maxRadius) {
        List<double[]> data = new ArrayList<>();
        for (int i = 0; i < crackCount; i++) {
            double baseAngle = 2.0 * Math.PI * i / crackCount;
            // 确定性伪随机：基于 i 的 seed
            long seed = (long) i * 2654435761L;
            java.util.Random rng = new java.util.Random(seed);
            double lengthScale = 0.6 + rng.nextDouble() * 0.4; // 0.6-1.0
            double jitterX = (rng.nextDouble() - 0.5) * 0.6;
            double jitterZ = (rng.nextDouble() - 0.5) * 0.6;
            data.add(new double[]{baseAngle, lengthScale, jitterX, jitterZ});
        }
        return data;
    }

    /**
     * 多层穹顶（3+ 层 sky dome）。
     * 在 center 上方画 layerCount 层不同半径/高度的穹顶（半球面）。
     *
     * @param center     穹顶中心
     * @param layerCount 层数
     * @param radii      每层半径（数组长度应 == layerCount）
     * @param heights    每层高度（y 偏移，数组长度应 == layerCount）
     * @param colors     每层颜色（数组长度应 == layerCount）
     * @param sizes      每层粒子大小（数组长度应 == layerCount）
     */
    protected void renderMultiSkyDome(Location center, int layerCount, double[] radii, double[] heights, Color[] colors, float[] sizes) {
        if (layerCount < 1 || radii == null || heights == null || colors == null || sizes == null) return;
        World w = center.getWorld();
        for (int layer = 0; layer < layerCount; layer++) {
            int idx = Math.min(layer, Math.min(Math.min(radii.length, heights.length), Math.min(colors.length, sizes.length)) - 1);
            double radius = radii[idx];
            double height = heights[idx];
            Color color = colors[idx];
            float size = sizes[idx];
            int points = (int) Math.max(48, radius * 12); // 粒子数随半径
            var dust = new Particle.DustOptions(color, size);
            for (int i = 0; i < points; i++) {
                // 均匀半球面分布（phi 0..π）
                double theta = 2.0 * Math.PI * i / points;
                double phi = Math.PI * (0.5 + 0.5 * Math.cos(Math.PI * i / points));
                double r = radius * (0.95 + 0.05 * Math.sin(theta * 3));
                double x = center.getX() + r * Math.sin(phi) * Math.cos(theta);
                double z = center.getZ() + r * Math.sin(phi) * Math.sin(theta);
                double y = center.getY() + height + r * Math.cos(phi);
                w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust, true);
            }
        }
    }

    /**
     * 高耸光柱（垂直+螺旋）。
     * 在 center 升起一根 height 高的光柱，半径 radius，绕中心螺旋（spinSpeed 控制旋转速度）。
     *
     * @param center    光柱底部
     * @param height    高度（推荐 5-30）
     * @param radius    柱半径（推荐 0.3-1.0）
     * @param color     颜色
     * @param size      粒子大小
     * @param spinSpeed 螺旋旋转速度（弧度/tick，推荐 0.1-0.5）
     */
    protected void renderPillar(Location center, double height, double radius, Color color, float size, double spinSpeed) {
        if (height < 1.0 || radius <= 0.0) return;
        World w = center.getWorld();
        var dust = new Particle.DustOptions(color, size);
        // v3.3 修复 F1 致命: 段数封顶 400 (避免 height=100 触发 400 段粒子爆炸)
        int segments = (int) Math.min(400, Math.max(20, height * 4));
        // 每段两层粒子：垂直主轴 + 螺旋外缘
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double y = center.getY() + height * t;
            // 1. 垂直主轴（中心直线）
            w.spawnParticle(Particle.DUST, center.getX(), y, center.getZ(), 1, 0, 0, 0, 0, dust, true);
            // 2. 螺旋外缘（3 条螺旋线，间隔 120°）
            double baseAngle = t * spinSpeed * segments; // tick 模拟：用 t * spinSpeed * segments（每次 render 自带 tick 增量）
            for (int spiral = 0; spiral < 3; spiral++) {
                double angle = baseAngle + 2.0 * Math.PI * spiral / 3;
                double x = center.getX() + radius * Math.cos(angle);
                double z = center.getZ() + radius * Math.sin(angle);
                w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust, true);
            }
            // 3. 偶尔加横向环（每 4 段一个）
            if (i % 4 == 0) {
                int ringPoints = 8;
                for (int p = 0; p < ringPoints; p++) {
                    double a = 2.0 * Math.PI * p / ringPoints;
                    double px = center.getX() + radius * 1.5 * Math.cos(a);
                    double pz = center.getZ() + radius * 1.5 * Math.sin(a);
                    w.spawnParticle(Particle.DUST, px, y, pz, 1, 0, 0, 0, 0, dust, true);
                }
            }
        }
    }
}
