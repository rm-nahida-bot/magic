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
 * 召唤魔法阵 v3 震撼增强版 — 核心记忆点：<b>召唤之门</b>
 *
 * <p>倒 5 芒星（半径 5.0）+ <b>传送门球壳（半径 3.0）</b> + <b>门框（5 边几何）</b> + <b>异界光涌出</b>
 * + 实体上涌（20 颗 ENTITY_EFFECT）+ <b>30 格黑紫光柱</b>（用 renderPillar）
 * + 4 层穹顶（renderMultiSkyDome）+ 36 条裂纹（renderGroundCracks）+ 4 层冲击波（renderShockwave）</p>
 *
 * <p>7 阶段时序（共 70t / 3.5 秒）：
 * <ul>
 *   <li>0-10t: 神秘开屏（30 PORTAL + 4 层冲击波 + 5 芒星锚点）</li>
 *   <li>10-25t: 倒 5 芒星（顶点 + 连线 + 稳定 + 旋转）</li>
 *   <li>25-40t: 传送门球壳（48 段球壳 + 30 PORTAL + 黑紫旋转）</li>
 *   <li>40-55t: 实体上涌（20 ENTITY_EFFECT + 50 LAVA_DRIP + 6 道逆向旋转环）</li>
 *   <li>55-65t: 30 格黑紫光柱（renderPillar） + 100 颗 MAGENTA 顶爆 + 3 层穹顶</li>
 *   <li>65-70t: 收尾（Portal Ambient + Trigger + 钟声 + 裂纹淡出）</li>
 * </ul>
 *
 * <p>调色板：MAGENTA / PURPLE / DEEP_PURPLE / DARK_PURPLE / BLACK / PORTAL_ORANGE</p>
 */
public class SummonVisual extends SpellVisual {

    // 设计文档原调色板
    private static final Color MAGENTA = Color.fromRGB(220, 0, 180);
    private static final Color PURPLE = Color.fromRGB(120, 40, 200);
    private static final Color DEEP_PURPLE = Color.fromRGB(60, 0, 100);
    // 任务说明加强调色板
    private static final Color DARK_PURPLE = Color.fromRGB(80, 20, 120);
    private static final Color BLACK = Color.fromRGB(20, 0, 40);
    private static final Color PORTAL_ORANGE = Color.fromRGB(255, 140, 40);

    private static final int TOTAL_TICKS = 70;

    private static final double STAR_RADIUS = 5.0;
    private static final int STAR_POINTS = 5;
    private static final double PORTAL_RADIUS = 3.0;
    private static final double PILLAR_HEIGHT = 30.0;
    private static final double PILLAR_RADIUS = 0.5;

    private final LivingEntity target;

    public SummonVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 开屏预热：30 颗 PORTAL 中心喷涌
        w.spawnParticle(Particle.PORTAL, head, 30, 0.5, 0.5, 0.5, 1.0, null, true);
        // 音效 1: ENDERMAN_TELEPORT（0t, 1.0f, 1.2f）
        w.playSound(head, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.0f, 1.2f);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // === 阶段 1: 0-10t 神秘开屏 ===
        if (tick >= 0 && tick <= 10) {
            // 0-3t: 30 颗 PORTAL（onStart 已放，这里补 tick 1-3 的余韵）
            if (tick >= 1 && tick <= 3) {
                w.spawnParticle(Particle.PORTAL, foot.getX(), foot.getY() + 0.5, foot.getZ(),
                    10, 0.3, 0.3, 0.3, 0.5, null, true);
            }
            // 4-7t: 4 层冲击波（品红+紫）0→4 格
            if (tick >= 4 && tick <= 7) {
                double sp = (double) (tick - 4) / 3.0;
                Color[] colors = new Color[] { MAGENTA, PURPLE, DEEP_PURPLE, DARK_PURPLE };
                renderShockwave(foot, 4, 4.0, sp, colors);
            }
            // 8-10t: 5 芒星底部锚点（5 个紫色小圆点）
            if (tick >= 8 && tick <= 10) {
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2;
                    double ax = foot.getX() + 0.3 * Math.cos(theta);
                    double az = foot.getZ() + 0.3 * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(PURPLE, 0.8f), true);
                }
            }
        }

        // === 阶段 2: 10-25t 倒 5 芒星 ===
        if (tick >= 10 && tick <= 25) {
            double starRotation = tick * 0.1; // 22-25t 旋转
            // 10-14t: 5 芒星顶点（5 颗紫珠，半径 5.0）
            if (tick <= 14) {
                double vertexProgress = (double) (tick - 10) / 4.0;
                double currentR = STAR_RADIUS * vertexProgress;
                if (currentR < 0.5) currentR = 0.5;
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2;
                    double px = foot.getX() + currentR * Math.cos(theta);
                    double pz = foot.getZ() + currentR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.5, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(PURPLE, 1.2f), true);
                }
            }
            // 14-25t: 5 芒星连线 + 稳定显示 + 旋转
            if (tick >= 14) {
                Location[] starVerts = new Location[STAR_POINTS];
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2 + starRotation;
                    double vx = foot.getX() + STAR_RADIUS * Math.cos(theta);
                    double vz = foot.getZ() + STAR_RADIUS * Math.sin(theta);
                    starVerts[i] = new Location(w, vx, foot.getY() + 0.5, vz);
                }
                // 5 条边
                for (int i = 0; i < STAR_POINTS; i++) {
                    int next = (i + 1) % STAR_POINTS;
                    drawLine(starVerts[i], starVerts[next], 8, PURPLE, 1.0f);
                }
            }
            // 音效 2: 5 芒星 (10t)
            if (tick == 10) {
                w.playSound(foot, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.0f, 0.8f);
            }
        }

        // === 阶段 3: 25-40t 传送门球壳 + 召唤之门（门框 + 异界光）===
        if (tick >= 25 && tick <= 40) {
            double shellRotation = tick * 0.1;
            // 25-30t: 球壳（半径 3.0，48 段）
            if (tick <= 30) {
                int segments = 48;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments + shellRotation;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = PORTAL_RADIUS;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(MAGENTA, 1.0f), true);
                }
                // 召唤之门：5 边门框线条（高度 6.0，半径 3.0，每条边 12 段 DUST）
                drawPortalFrame(foot, shellRotation, MAGENTA, 1.2f);
            }
            // 30-35t: 球壳 + 30 颗 PORTAL + 门框 + 异界光涌出
            else if (tick <= 35) {
                int segments = 48;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments + shellRotation;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = PORTAL_RADIUS;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(MAGENTA, 1.0f), true);
                }
                // 30 颗 PORTAL
                for (int i = 0; i < 30; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = Math.random() * 2.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.PORTAL, x, y, z, 1, 0, 0.1, 0, 0.5, null, true);
                }
                // 召唤之门：门框 + 异界光（门内涌出 PORTAL_ORANGE）
                drawPortalFrame(foot, shellRotation, MAGENTA, 1.2f);
                drawPortalInnerGlow(foot, 12, PORTAL_ORANGE);
            }
            // 35-40t: 黑紫旋转（球壳 + PORTAL 同步旋转）+ 门框 + 异界光
            else {
                int segments = 48;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments + shellRotation;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = PORTAL_RADIUS;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(DEEP_PURPLE, 1.0f), true);
                }
                for (int i = 0; i < 30; i++) {
                    double theta = 2.0 * Math.PI * Math.random() + shellRotation;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = Math.random() * 2.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.PORTAL, x, y, z, 1, 0, 0.1, 0, 0.5, null, true);
                }
                // 召唤之门：黑紫门框 + 异界光
                drawPortalFrame(foot, shellRotation, DEEP_PURPLE, 1.2f);
                drawPortalInnerGlow(foot, 15, PORTAL_ORANGE);
            }
            // 音效 3: 球壳 (25t)
            if (tick == 25) {
                w.playSound(foot, Sound.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 1.0f, 0.8f);
            }
        }

        // === 阶段 4: 40-55t 实体上涌 ===
        if (tick >= 40 && tick <= 55) {
            // 40-45t: 20 颗 ENTITY_EFFECT 从中心向上涌（h=0→3.0）
            if (tick <= 45) {
                double surgeProgress = (double) (tick - 40) / 5.0;
                double surgeH = 3.0 * surgeProgress;
                for (int i = 0; i < 20; i++) {
                    double theta = 2.0 * Math.PI * i / 20;
                    double r = 0.5 + Math.random() * 0.5;
                    double x = foot.getX() + r * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(theta);
                    double y = foot.getY() + 0.5 + surgeH * (0.8 + 0.2 * Math.random());
                    w.spawnParticle(Particle.ENTITY_EFFECT, x, y, z, 1, 0, 0.05, 0, 0.0,
                        PURPLE, true);
                }
            }
            // 45-50t: 50 颗 LAVA_DRIP 中心爆裂
            else if (tick <= 50) {
                if (tick == 45) {
                    for (int i = 0; i < 50; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = Math.random() * 1.5;
                        double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = foot.getY() + 0.5 + r * Math.cos(phi);
                        w.spawnParticle(Particle.DRIPPING_LAVA, x, y, z, 1, 0, 0.1, 0, 0.0, null, true);
                    }
                }
            }
            // 50-55t: 6 道逆向旋转环（半径 2.0→4.0 收缩，逆向旋）
            else {
                double ringProgress = (double) (tick - 50) / 5.0;
                double ringR = 2.0 + 2.0 * ringProgress;
                double ringRotation = -tick * 0.2; // 逆向旋
                int rings = 6;
                int ringPoints = 16;
                for (int r = 0; r < rings; r++) {
                    double phaseOffset = 2.0 * Math.PI * r / rings + ringRotation;
                    for (int p = 0; p < ringPoints; p++) {
                        double theta = phaseOffset + 2.0 * Math.PI * p / ringPoints;
                        double px = foot.getX() + ringR * Math.cos(theta);
                        double pz = foot.getZ() + ringR * Math.sin(theta);
                        w.spawnParticle(Particle.DUST, px, foot.getY() + 0.3, pz, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(MAGENTA, 1.0f), true);
                    }
                }
            }
            // 音效 4: 实体上涌 (40t)
            if (tick == 40) {
                w.playSound(foot, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.0f, 1.0f);
            }
            // 音效 5: 逆向旋转 (50t)
            if (tick == 50) {
                w.playSound(foot, Sound.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.6f, 0.5f);
            }
        }

        // === 阶段 5: 55-65t 30 格黑紫光柱（renderPillar）+ 顶爆 + 3 层穹顶（renderMultiSkyDome）===
        if (tick >= 55 && tick <= 65) {
            // 55-60t: 中心 30 格黑紫光柱 — 用基类 renderPillar（v3 新工具）
            if (tick <= 60) {
                double pillarProgress = (double) (tick - 55) / 5.0;
                Color pillarColor = blend(BLACK, DARK_PURPLE, pillarProgress);
                // 高度渐进：5 个 tick 充满到 30 格
                double currentH = PILLAR_HEIGHT * pillarProgress;
                if (currentH < 1.0) currentH = 1.0;
                renderPillar(foot, currentH, PILLAR_RADIUS, pillarColor, 1.0f, 0.2);
            }
            // 60-65t: 顶端炸 100 颗 MAGENTA 粒子（半径 1.0→3.0 球壳）
            else {
                if (tick == 60) {
                    Location top = new Location(w, foot.getX(), foot.getY() + PILLAR_HEIGHT, foot.getZ());
                    for (int i = 0; i < 100; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 1.0 + Math.random() * 2.0;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0.1, 0, 0.0,
                            new Particle.DustOptions(MAGENTA, 1.2f), true);
                    }
                }
            }
            // 55-65t: 3 层穹顶（renderMultiSkyDome — 之前漏掉，必加）
            // 3 层叠加：内层黑紫、中层紫、外层品红（异界光天幕感）
            if (tick >= 55 && tick <= 65) {
                double domeProgress = (double) (tick - 55) / 10.0; // 0..1
                double innerR = 2.0 + 1.0 * domeProgress;
                double midR = 4.0 + 2.0 * domeProgress;
                double outerR = 7.0 + 3.0 * domeProgress;
                double[] radii = new double[] { innerR, midR, outerR };
                double[] heights = new double[] { 1.0, 2.0, 3.5 };
                Color[] colors = new Color[] {
                    blend(BLACK, DARK_PURPLE, 0.7),     // 内层：黑紫（召唤核心）
                    blend(DARK_PURPLE, PURPLE, 0.5),   // 中层：紫
                    blend(PURPLE, MAGENTA, domeProgress) // 外层：紫→品红（异界光渐变）
                };
                float[] sizes = new float[] { 1.0f, 1.1f, 1.2f };
                renderMultiSkyDome(foot.add(0, 0.5, 0), 3, radii, heights, colors, sizes);
            }
            // 音效 6: 黑紫光柱 (55t)
            if (tick == 55) {
                w.playSound(foot, Sound.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
        }

        // === 阶段 6: 65-70t 收尾 ===
        if (tick >= 65 && tick <= 70) {
            // 65-67t: BLOCK_PORTAL_AMBIENT
            if (tick == 65) {
                w.playSound(foot, Sound.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, 1.0f, 0.8f);
            }
            // 67-70t: BLOCK_PORTAL_TRIGGER + 钟声 + 完成
            if (tick == 67) {
                w.playSound(foot, Sound.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 1.0f, 1.0f);
            } else if (tick == 68) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            } else if (tick == 69) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            } else if (tick == 70) {
                w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            // 65-67t: 裂纹淡出（renderGroundCracks，36 条 × 8 格）
            if (tick <= 67) {
                double visibility = 0.6 * (1.0 - (tick - 65) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 8, 8.0, visibility, DEEP_PURPLE, 0.9f);
                }
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 终场 PORTAL 余韵
        w.spawnParticle(Particle.PORTAL, head, 20, 0.3, 0.3, 0.3, 0.5, null, true);
        // v3.2 独有粒子 #1: GLOW_SQUID_INK 异界墨 (召唤异界渗透, 8/8 spell 独有)
        for (int i = 0; i < 12; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = Math.random() * 1.5;
            w.spawnParticle(Particle.GLOW_SQUID_INK,
                head.getX() + r * Math.cos(angle), head.getY() + (Math.random() - 0.5) * 2.0, head.getZ() + r * Math.sin(angle),
                1, 0, -0.05 - Math.random() * 0.05, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: DRIPPING_OBSIDIAN_TEAR 异界泪 (召唤的代价, 8/8 spell 独有)
        for (int i = 0; i < 6; i++) {
            double angle = 2 * Math.PI * i / 6;
            double r = 0.5;
            w.spawnParticle(Particle.DRIPPING_OBSIDIAN_TEAR,
                head.getX() + r * Math.cos(angle), head.getY() + 1.5, head.getZ() + r * Math.sin(angle),
                1, 0, -0.2, 0, 0, null, true);
        }
    }

    // ========== 工具方法：召唤之门视觉 ==========

    /**
     * 召唤之门门框：在传送门球壳基础上叠加 5 边几何门框（5 条竖棱 + 5 条顶环 + 5 条地环）。
     * 这是核心记忆点"召唤之门"的门框线条。
     *
     * @param center    门的底部中心
     * @param rotation  整体旋转角（与球壳同步）
     * @param color     门框颜色
     * @param size      粒子大小
     */
    private void drawPortalFrame(Location center, double rotation, Color color, float size) {
        World w = center.getWorld();
        double frameRadius = PORTAL_RADIUS;
        double frameHeight = 6.0;
        int sides = STAR_POINTS; // 5 边
        // 1. 5 条竖棱（地→顶）
        for (int i = 0; i < sides; i++) {
            double theta = 2.0 * Math.PI * i / sides - Math.PI / 2 + rotation;
            double x = center.getX() + frameRadius * Math.cos(theta);
            double z = center.getZ() + frameRadius * Math.sin(theta);
            var p1 = new Location(w, x, center.getY() + 0.1, z);
            var p2 = new Location(w, x, center.getY() + frameHeight, z);
            drawLine(p1, p2, 12, color, size);
        }
        // 2. 5 条地环（闭合）
        for (int i = 0; i < sides; i++) {
            double t1 = 2.0 * Math.PI * i / sides - Math.PI / 2 + rotation;
            double t2 = 2.0 * Math.PI * ((i + 1) % sides) / sides - Math.PI / 2 + rotation;
            var p1 = new Location(w,
                center.getX() + frameRadius * Math.cos(t1), center.getY() + 0.1,
                center.getZ() + frameRadius * Math.sin(t1));
            var p2 = new Location(w,
                center.getX() + frameRadius * Math.cos(t2), center.getY() + 0.1,
                center.getZ() + frameRadius * Math.sin(t2));
            drawLine(p1, p2, 8, color, size);
        }
        // 3. 5 条顶环（闭合）
        for (int i = 0; i < sides; i++) {
            double t1 = 2.0 * Math.PI * i / sides - Math.PI / 2 + rotation;
            double t2 = 2.0 * Math.PI * ((i + 1) % sides) / sides - Math.PI / 2 + rotation;
            var p1 = new Location(w,
                center.getX() + frameRadius * Math.cos(t1), center.getY() + frameHeight,
                center.getZ() + frameRadius * Math.sin(t1));
            var p2 = new Location(w,
                center.getX() + frameRadius * Math.cos(t2), center.getY() + frameHeight,
                center.getZ() + frameRadius * Math.sin(t2));
            drawLine(p1, p2, 8, color, size);
        }
    }

    /**
     * 异界光：从门内涌出的 PORTAL_ORANGE 光点（核心记忆点"召唤之门"的关键表现）。
     * 在门中心区域随机生成 N 颗向外的光点，模拟门内异界的光芒溢出。
     *
     * @param center 门中心
     * @param count  光点数量
     * @param color  异界光颜色（推荐 PORTAL_ORANGE）
     */
    private void drawPortalInnerGlow(Location center, int count, Color color) {
        World w = center.getWorld();
        var dust = new Particle.DustOptions(color, 1.1f);
        for (int i = 0; i < count; i++) {
            double theta = 2.0 * Math.PI * Math.random();
            double phi = Math.acos(2.0 * Math.random() - 1.0);
            double r = Math.random() * 2.0;
            double x = center.getX() + r * Math.sin(phi) * Math.cos(theta);
            double z = center.getZ() + r * Math.sin(phi) * Math.sin(theta);
            double y = center.getY() + 0.5 + 2.0 + r * Math.cos(phi); // 偏门中上
            w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust, true);
        }
        // 再撒少量向上飘的异界光
        for (int i = 0; i < count / 2; i++) {
            double theta = 2.0 * Math.PI * Math.random();
            double r = Math.random() * 1.5;
            double x = center.getX() + r * Math.cos(theta);
            double z = center.getZ() + r * Math.sin(theta);
            double y = center.getY() + 6.0 + Math.random() * 2.0;
            w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0.2, 0, 0.05, dust, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
