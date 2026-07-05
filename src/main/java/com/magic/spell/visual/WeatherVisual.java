package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 天象魔法阵 v3 震撼增强版 — 核心记忆点：<b>天地变色</b>
 *
 * <p>3 层穹顶（乌云盖顶）+ 6 道云环（半径 6.0→2.5）+ 太阳/雨滴切换
 * + <b>20 格天雷柱</b>（renderPillar 实现）+ 3 道水平闪电 + 风向龙卷（300 颗螺旋粒子）</p>
 *
 * <p>6 阶段时序（共 75t / 3.75 秒）：
 * <ul>
 *   <li>0-10t: 风云开屏（30 CLOUD 中心喷涌 + 4 层冲击波 0→4 格 + 6 道云环底部锚点）</li>
 *   <li>10-25t: 6 道云环（半径 6.0/5.0/4.0/3.5/3.0/2.5，CYAN/GOLD/WHITE/DEEP_BLUE/GOLD/CYAN）</li>
 *   <li>25-40t: 太阳/雨滴切换（晴天 24 太阳 / 雨滴 64 颗 / 混合 12+32）</li>
 *   <li>40-55t: 20 格天雷柱（renderPillar + 顶部 30 ELECTRIC_SPARK + 3 道水平闪电 + 3 层穹顶）</li>
 *   <li>55-65t: 风向龙卷（300 颗螺旋 + 36 条裂纹 + 1 层大穹顶收尾）</li>
 *   <li>65-75t: 收尾（ENDERMAN_TELEPORT + 雷声延迟 + Beacon Ambient）</li>
 * </ul>
 *
 * <p>调色板：CYAN / LIGHT_BLUE / WHITE / DARK_GRAY（参考任务规范），
 * 辅助 GOLD / DEEP_BLUE 复现 design-doc 阶段 2/3/5 的色调（保持视觉一致）</p>
 */
public class WeatherVisual extends SpellVisual {

    // === 任务规范主调色板 ===
    private static final Color CYAN       = Color.fromRGB(0, 200, 200);
    private static final Color LIGHT_BLUE = Color.fromRGB(100, 200, 255);
    private static final Color WHITE      = Color.fromRGB(255, 255, 255);
    private static final Color DARK_GRAY  = Color.fromRGB(40, 40, 40);

    // === design-doc 阶段 2/3/5 辅助色（保持视觉一致） ===
    private static final Color GOLD      = Color.fromRGB(220, 180, 60);
    private static final Color DEEP_BLUE = Color.fromRGB(20, 40, 120);

    private static final int TOTAL_TICKS = 75;

    private final LivingEntity target;

    public WeatherVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 音效 1: WEATHER_RAIN 开屏（0t）
        w.playSound(head, Sound.WEATHER_RAIN, SoundCategory.WEATHER, 1.0f, 0.8f);
        // 0-3t: 30 颗 CLOUD 中心喷涌
        for (int i = 0; i < 30; i++) {
            double theta = 2.0 * Math.PI * Math.random();
            double r = Math.random() * 1.5;
            double x = head.getX() + r * Math.cos(theta);
            double z = head.getZ() + r * Math.sin(theta);
            w.spawnParticle(Particle.CLOUD, x, head.getY(), z, 1, 0, 0.2, 0, 0.05, null, true);
        }
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // ====================================================================
        // 阶段 1: 0-10t 风云开屏
        // ====================================================================
        if (tick >= 0 && tick <= 10) {
            // 1-3t: 30 颗 CLOUD 中心补密（onStart 已放 30 颗）
            if (tick >= 1 && tick <= 3) {
                w.spawnParticle(Particle.CLOUD, foot.getX(), foot.getY() + 1.0, foot.getZ(),
                    10, 0.3, 0.3, 0.3, 0.02, null, true);
            }

            // 4-7t: 4 层冲击波（青+金+白+深蓝）0→4 格
            if (tick >= 4 && tick <= 7) {
                double sp = (double) (tick - 4) / 3.0;
                Color[] colors = new Color[] { CYAN, GOLD, WHITE, DEEP_BLUE };
                renderShockwave(foot, 4, 4.0, sp, colors);
            }

            // 8-10t: 6 道云环底部锚点（6 个青色小圆点）
            if (tick >= 8 && tick <= 10) {
                for (int i = 0; i < 6; i++) {
                    double theta = 2.0 * Math.PI * i / 6.0;
                    double ax = foot.getX() + 0.3 * Math.cos(theta);
                    double az = foot.getZ() + 0.3 * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(CYAN, 0.8f), true);
                }
            }
        }

        // ====================================================================
        // 阶段 2: 10-25t 6 道云环（半径 6.0/5.0/4.0/3.5/3.0/2.5）
        // ====================================================================
        if (tick >= 10 && tick <= 25) {
            double[] radii  = new double[] { 6.0, 5.0, 4.0, 3.5, 3.0, 2.5 };
            Color[]  colors = new Color[]  { CYAN, GOLD, WHITE, DEEP_BLUE, GOLD, CYAN };
            int ringIndex = (tick - 10) / 3;
            if (ringIndex >= 6) ringIndex = 5;

            // 渲染所有已浮现的环（保持）
            for (int r = 0; r <= ringIndex; r++) {
                double keepR = radii[r];
                int segments = 60;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double px = foot.getX() + keepR * Math.cos(theta);
                    double pz = foot.getZ() + keepR * Math.sin(theta);
                    double py = foot.getY() + 0.3 + 0.3 * r;
                    w.spawnParticle(Particle.CLOUD, px, py, pz, 1, 0, 0, 0, 0.0, null, true);
                }
            }
            // 音效 2: WEATHER_RAIN_ABOVE (10t)
            if (tick == 10) {
                w.playSound(foot, Sound.WEATHER_RAIN_ABOVE, SoundCategory.WEATHER, 1.0f, 0.6f);
            }
        }

        // ====================================================================
        // 阶段 3: 25-40t 太阳/雨滴切换
        // ====================================================================
        if (tick >= 25 && tick <= 40) {
            // 25-30t: 晴天模式 - 24 颗太阳粒子（半径 1.5 球壳，GOLD 球）
            if (tick <= 30) {
                int sunCount = 24;
                for (int i = 0; i < sunCount; i++) {
                    double theta = 2.0 * Math.PI * i / sunCount;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = 1.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 1.0 + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 1.2f), true);
                }
            }
            // 30-35t: 雨滴模式 - 64 颗 RAIN 从 10 格高向下倾盆
            else if (tick <= 35) {
                int rainCount = 64;
                for (int i = 0; i < rainCount; i++) {
                    double rx = foot.getX() + (Math.random() - 0.5) * 8.0;
                    double rz = foot.getZ() + (Math.random() - 0.5) * 8.0;
                    double ry = foot.getY() + 10.0;
                    w.spawnParticle(Particle.RAIN, rx, ry, rz, 1, 0, -0.5, 0, 0.0, null, true);
                }
            }
            // 35-40t: 混合模式 - 12 颗太阳 + 32 颗雨滴交替
            else {
                int sunCount = 12;
                for (int i = 0; i < sunCount; i++) {
                    double theta = 2.0 * Math.PI * i / sunCount + tick * 0.1;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = 1.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 1.0 + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 1.2f), true);
                }
                int rainCount = 32;
                for (int i = 0; i < rainCount; i++) {
                    double rx = foot.getX() + (Math.random() - 0.5) * 8.0;
                    double rz = foot.getZ() + (Math.random() - 0.5) * 8.0;
                    double ry = foot.getY() + 10.0;
                    w.spawnParticle(Particle.RAIN, rx, ry, rz, 1, 0, -0.5, 0, 0.0, null, true);
                }
            }
            // 音效 3: ENDERMAN_TELEPORT 切换 (25t)
            if (tick == 25) {
                w.playSound(foot, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.6f, 1.2f);
            }
        }

        // ====================================================================
        // 阶段 4: 40-55t 20 格天雷柱（renderPillar）+ 闪电 + 穹顶
        // ====================================================================
        if (tick >= 40 && tick <= 55) {
            // 40-45t: 中心 20 格天雷柱（renderPillar：紫白交替，半径 0.4）
            if (tick <= 45) {
                double pillarProgress = (double) (tick - 40) / 5.0;
                double pillarH = 20.0 * pillarProgress;
                if (pillarH < 1.0) pillarH = 1.0;
                // renderPillar 紫色 + 白色交替（按 tick 奇偶切换颜色）
                Color pillarColor = (tick % 2 == 0) ? DEEP_BLUE : WHITE;
                renderPillar(foot, pillarH, 0.4, pillarColor, 1.0f, 0.25);

                // 41-45t 加一圈雷光带（ELECTRIC_SPARK 螺旋上升）
                if (tick >= 41) {
                    int sparks = 20;
                    double sparkAngle = tick * 0.6;
                    for (int i = 0; i < sparks; i++) {
                        double t = (double) i / sparks;
                        double y = foot.getY() + pillarH * t;
                        double r = 0.7;
                        double a = sparkAngle + 2.0 * Math.PI * t * 3.0;
                        w.spawnParticle(Particle.ELECTRIC_SPARK,
                            foot.getX() + r * Math.cos(a), y, foot.getZ() + r * Math.sin(a),
                            1, 0, 0, 0, 0.0, null, true);
                    }
                }
            }

            // 45-50t: 顶部炸 30 颗 ELECTRIC_SPARK
            else if (tick <= 50) {
                if (tick == 45) {
                    Location top = new Location(w, foot.getX(), foot.getY() + 20.0, foot.getZ());
                    for (int i = 0; i < 30; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = Math.random() * 2.0;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        w.spawnParticle(Particle.ELECTRIC_SPARK, x, y, z, 1, 0, 0, 0, 0.0, null, true);
                    }
                }
                // 顶部维持少许雷光
                if (tick >= 47) {
                    Location top = new Location(w, foot.getX(), foot.getY() + 20.0, foot.getZ());
                    for (int i = 0; i < 10; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double r = Math.random() * 1.5;
                        w.spawnParticle(Particle.ELECTRIC_SPARK,
                            top.getX() + r * Math.cos(theta), top.getY(), top.getZ() + r * Math.sin(theta),
                            1, 0, 0, 0, 0.0, null, true);
                    }
                }
            }

            // 50-55t: 3 道水平闪电（每道 30 段，半径 4.0）
            // + 3 层穹顶（乌云盖顶）— 核心记忆点"天地变色"在此最强烈
            else {
                // 3 道水平闪电
                for (int lightning = 0; lightning < 3; lightning++) {
                    double angle = 2.0 * Math.PI * lightning / 3.0 + tick * 0.1;
                    Location p1 = new Location(w,
                        foot.getX() + 4.0 * Math.cos(angle),
                        foot.getY() + 1.0 + lightning * 0.3,
                        foot.getZ() + 4.0 * Math.sin(angle));
                    Location p2 = new Location(w,
                        foot.getX() + 4.0 * Math.cos(angle + Math.PI),
                        foot.getY() + 1.0 + lightning * 0.3,
                        foot.getZ() + 4.0 * Math.sin(angle + Math.PI));
                    drawLine(p1, p2, 30, WHITE, 1.0f);
                }
                // 3 层穹顶（天地变色）：乌云盖顶——3 层 DARK_GRAY/CYAN/LIGHT_BLUE
                if (tick == 50) {
                    Location domeCenter = foot.clone().add(0, 0.5, 0);
                    double[] radii   = new double[] { 4.0, 6.0, 8.0 };
                    double[] heights = new double[] { 3.0, 5.0, 7.0 };
                    Color[]  dcolors = new Color[]  { DARK_GRAY, CYAN, LIGHT_BLUE };
                    float[]  sizes   = new float[]  { 1.0f, 1.1f, 1.2f };
                    renderMultiSkyDome(domeCenter, 3, radii, heights, dcolors, sizes);
                }
            }

            // 音效 4: 天雷柱 (40t)
            if (tick == 40) {
                w.playSound(foot, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 8.0f, 0.7f);
            }
            // 音效 5: 闪电 (50t)
            if (tick == 50) {
                w.playSound(foot, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 4.0f, 0.7f);
            }
        }

        // ====================================================================
        // 阶段 5: 55-65t 风向龙卷（300 颗螺旋）+ 36 条裂纹
        // ====================================================================
        if (tick >= 55 && tick <= 65) {
            // 55-60t: 螺旋粒子上升（300 颗 CLOUD 沿螺旋路径 r=2.0→1.0，h=0→10）
            if (tick <= 60) {
                int tornadoCount = 300;
                for (int i = 0; i < tornadoCount; i++) {
                    double hProgress = (double) i / tornadoCount;
                    double tHeight = 10.0 * hProgress;
                    double tRadius = 2.0 - 1.0 * hProgress;
                    double tAngle = hProgress * 6.0 * Math.PI + tick * 0.3;
                    double tx = foot.getX() + tRadius * Math.cos(tAngle);
                    double tz = foot.getZ() + tRadius * Math.sin(tAngle);
                    double ty = foot.getY() + tHeight;
                    w.spawnParticle(Particle.CLOUD, tx, ty, tz, 1, 0, 0.05, 0, 0.0, null, true);
                }
                // 龙卷期间叠加 1 层大穹顶——天地变色收尾
                if (tick == 55) {
                    Location domeCenter = foot.clone().add(0, 0.5, 0);
                    double[] radii   = new double[] { 8.0 };
                    double[] heights = new double[] { 6.0 };
                    Color[]  dcolors = new Color[]  { DARK_GRAY };
                    float[]  sizes   = new float[]  { 1.2f };
                    renderMultiSkyDome(domeCenter, 1, radii, heights, dcolors, sizes);
                }
            }
            // 60-65t: renderGroundCracks（36 条，maxRadius 8.0, visibility 0.6, DEEP_BLUE）
            else {
                if (tick == 60) {
                    renderGroundCracks(foot, 36, 30, 8.0, 0.6, DEEP_BLUE, 0.9f);
                }
            }
            // 音效 6: 龙卷 (65t)
            if (tick == 65) {
                w.playSound(foot, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.6f, 1.0f);
            }
        }

        // ====================================================================
        // 阶段 6: 65-75t 收尾
        // ====================================================================
        if (tick >= 65 && tick <= 75) {
            // 65t: ENDERMAN_TELEPORT（龙卷尾声）
            if (tick == 65) {
                w.playSound(foot, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.6f, 1.2f);
            }
            // 67-70t: 雷声延迟
            if (tick == 67) {
                w.playSound(foot, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 8.0f, 0.7f);
            }
            // 70-75t: Beacon Ambient + 钟声
            if (tick == 70) {
                w.playSound(foot, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 2.5f, 0.4f);
            } else if (tick == 72) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 终场 CLOUD 余韵
        w.spawnParticle(Particle.CLOUD, head, 15, 0.3, 0.3, 0.3, 0.05, null, true);
        // 终场天雷余韵 ELECTRIC_SPARK
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double r = 1.5;
            w.spawnParticle(Particle.ELECTRIC_SPARK,
                head.getX() + r * Math.cos(theta), head.getY() + 0.5, head.getZ() + r * Math.sin(theta),
                1, 0, 0, 0, 0.0, null, true);
        }
        // v3.2 独有粒子 #1: SNOWFLAKE 雪花 (天地变色的"天", 8/8 spell 独有)
        for (int i = 0; i < 20; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = Math.random() * 2.5;
            w.spawnParticle(Particle.SNOWFLAKE,
                head.getX() + r * Math.cos(angle), head.getY() + 2.0 + Math.random() * 0.5, head.getZ() + r * Math.sin(angle),
                1, 0, -0.15 - Math.random() * 0.1, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: GUST 风线粒子 (天地变色的"地", 8/8 spell 独有)
        for (int i = 0; i < 6; i++) {
            double angle = 2 * Math.PI * i / 6;
            w.spawnParticle(Particle.GUST,
                head.getX() + 0.5 * Math.cos(angle), head.getY() - 1.0, head.getZ() + 0.5 * Math.sin(angle),
                1, 0.2 * Math.cos(angle), 0.05, 0.2 * Math.sin(angle), 0.05, null, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
