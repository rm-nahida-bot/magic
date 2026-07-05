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
 * 时流魔法阵 v3 震撼增强版 — 核心记忆点：<b>巨塔时钟</b>
 *
 * <p>12 链时钟塔（5.0 格半径，每道 30 段）+ <b>时针 + 分针</b> + 12 时刻度环
 * + 12 时垂直数字塔（0.5/1.0/.../6.0 高度递进） + <b>三棱镜</b>（height 6.0 / radius 3.0）
 * + 3 层时间涟漪 + 4 层冲击波 + 36 条裂纹 + <b>3 层时空穹顶</b>（撕裂时裂口边缘）</p>
 *
 * <p>7 阶段时序（共 75t / 3.75 秒）：
 * <ul>
 *   <li>0-12t: 紫金冲击波（4 层 0→8/10/12 格 + 12 链底部锚点）</li>
 *   <li>12-28t: 12 链时钟塔升起（4+4+4 道金链延伸 + 360 粒/帧稳定）</li>
 *   <li>28-50t: 巨塔时钟面展开（12 刻度 + 12 时刻度垂直数字塔 + 时针 + 分针 + 三棱镜，606 粒/帧峰值）</li>
 *   <li>50-65t: 时间涟漪（3 层 2.0→4.0 / 4.0→6.0 / 6.0→8.0 收缩 + 36 条裂纹淡入）</li>
 *   <li>65-72t: 时空撕裂（三棱镜暴升 7 格 + 3 层时空穹顶 + 200 紫金粒子 + 30 PORTAL）</li>
 *   <li>72-75t: 收尾（裂纹淡出 + 钟声 + Beacon 关闭）</li>
 * </ul>
 *
 * <p>调色板：DEEP_PURPLE / PURPLE / CHAIN_GOLD / ORANGE / SOFT_CYAN</p>
 */
public class TimeVisual extends SpellVisual {

    private static final Color DEEP_PURPLE = Color.fromRGB(60, 0, 100);
    private static final Color PURPLE = Color.fromRGB(120, 40, 200);
    private static final Color CHAIN_GOLD = Color.fromRGB(220, 180, 60);
    private static final Color ORANGE = Color.fromRGB(255, 130, 50);
    private static final Color SOFT_CYAN = Color.fromRGB(150, 220, 255);

    private static final int TOTAL_TICKS = 75;

    private static final double CHAIN_RADIUS = 5.0;
    private static final int CHAIN_COUNT = 12;
    private static final int CHAIN_SEGMENTS = 30;

    private static final double CLOCK_RADIUS = 5.0;
    private static final int CLOCK_TICKS = 12;

    private final LivingEntity target;

    public TimeVisual(Plugin plugin, Player caster, LivingEntity target) {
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
        // 音效 1: BLOCK_BEACON_ACTIVATE (0t, 0.8f, 1.2f) — 开屏
        w.playSound(head, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8f, 1.2f);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // === 阶段 1: 0-12t 紫金冲击波（4 层 0→8/10/12 格 + 12 链底部锚点） ===
        if (tick >= 1 && tick <= 9) {
            // 1-9t: 4 层冲击波（白→金→紫→青，4 层 0→8/10/12 格）
            double shockProgress = (double) (tick - 1) / 9.0;
            Color[] colors = new Color[] { Color.WHITE, CHAIN_GOLD, DEEP_PURPLE, SOFT_CYAN };
            renderShockwave(foot, 4, 12.0, shockProgress, colors);
        }
        // 10-12t: 12 链底部锚点（12 个深紫小圆点）
        if (tick >= 10 && tick <= 12) {
            for (int i = 0; i < CHAIN_COUNT; i++) {
                double theta = 2.0 * Math.PI * i / CHAIN_COUNT;
                double ax = foot.getX() + 0.3 * Math.cos(theta);
                double az = foot.getZ() + 0.3 * Math.sin(theta);
                w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(DEEP_PURPLE, 0.8f), true);
            }
        }

        // === 阶段 2: 12-28t 12 链时钟塔升起 ===
        if (tick >= 12 && tick <= 28) {
            // 12-23t: 4+4+4 链分批延伸（每批 4 道金链，每 tick 旋转 5°）
            if (tick <= 23) {
                int batch = (tick - 12) / 4; // 0,1,2
                int chainStart = batch * 4;
                double chainProgress = (double) ((tick - 12) % 4 + 1) / 4.0;
                double rotation = tick * Math.PI / 36.0; // 5°/t
                for (int c = chainStart; c < chainStart + 4; c++) {
                    double theta = 2.0 * Math.PI * c / CHAIN_COUNT + rotation;
                    double ex = foot.getX() + CHAIN_RADIUS * chainProgress * Math.cos(theta);
                    double ez = foot.getZ() + CHAIN_RADIUS * chainProgress * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.2, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                    drawLine(root, tip, CHAIN_SEGMENTS, CHAIN_GOLD, 1.0f);
                }
            }
            // 24-28t: 12 链稳定显示（每 tick 刷新）
            else {
                double rotation = tick * Math.PI / 36.0;
                for (int c = 0; c < CHAIN_COUNT; c++) {
                    double theta = 2.0 * Math.PI * c / CHAIN_COUNT + rotation;
                    double ex = foot.getX() + CHAIN_RADIUS * Math.cos(theta);
                    double ez = foot.getZ() + CHAIN_RADIUS * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.2, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                    drawLine(root, tip, CHAIN_SEGMENTS, CHAIN_GOLD, 1.0f);
                }
            }
            // 音效 2: 12 链升起 (12t)
            if (tick == 12) {
                w.playSound(foot, Sound.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 4.0f, 0.8f);
            }
            // 音效 3: 链稳定 (20t)
            if (tick == 20) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            }
        }

        // === 阶段 3: 28-50t 巨塔时钟面展开（606 粒/帧峰值） ===
        if (tick >= 28 && tick <= 50) {
            // 28-30t: 12 时刻度盘（半径 5.0，CHAIN_GOLD，主刻度 + 副刻度）
            if (tick <= 30) {
                for (int i = 0; i < CLOCK_TICKS; i++) {
                    double theta = 2.0 * Math.PI * i / CLOCK_TICKS;
                    double px = foot.getX() + CLOCK_RADIUS * Math.cos(theta);
                    double pz = foot.getZ() + CLOCK_RADIUS * Math.sin(theta);
                    // 主刻度（粗大金粒）
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.05, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(CHAIN_GOLD, 1.2f), true);
                    // 副刻度（向内偏移 0.4 格，深紫小粒）
                    double inX = foot.getX() + (CLOCK_RADIUS - 0.4) * Math.cos(theta);
                    double inZ = foot.getZ() + (CLOCK_RADIUS - 0.4) * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, inX, foot.getY() + 0.05, inZ, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(DEEP_PURPLE, 0.7f), true);
                }
            }
            // 30-50t: 时针每 tick 转 30°（ORANGE 链，长 4.5）
            if (tick >= 30) {
                double hourAngle = tick * Math.PI / 6.0; // 30°/t
                double hx = foot.getX() + 4.5 * Math.cos(hourAngle);
                double hz = foot.getZ() + 4.5 * Math.sin(hourAngle);
                Location hTip = new Location(w, hx, foot.getY() + 0.2, hz);
                Location hRoot = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                drawLine(hRoot, hTip, 30, ORANGE, 1.1f);
            }
            // 30-50t: 分针每 tick 转 72°（CHAIN_GOLD 链，长 5.0，更细更快）
            if (tick >= 30) {
                double minuteAngle = tick * 2.0 * Math.PI / 5.0; // 360°/5t
                double mx = foot.getX() + 5.0 * Math.cos(minuteAngle);
                double mz = foot.getZ() + 5.0 * Math.sin(minuteAngle);
                Location mTip = new Location(w, mx, foot.getY() + 0.4, mz);
                Location mRoot = new Location(w, foot.getX(), foot.getY() + 0.4, foot.getZ());
                drawLine(mRoot, mTip, 30, CHAIN_GOLD, 0.9f);
            }
            // 32-50t: 12 时垂直数字塔（巨塔感：12 时刻度点沿 Y 轴垂直叠加 0.5/1.0/.../3.0）
            if (tick >= 32) {
                int stackCount = 6; // 每个时刻度点垂直叠 6 层 → 12×6 = 72 粒
                double stackHeight = 3.0;
                double stackOffset = tick * 0.05; // 整体微旋，强化时间流动感
                for (int i = 0; i < CLOCK_TICKS; i++) {
                    double theta = 2.0 * Math.PI * i / CLOCK_TICKS + stackOffset;
                    double baseX = foot.getX() + CLOCK_RADIUS * Math.cos(theta);
                    double baseZ = foot.getZ() + CLOCK_RADIUS * Math.sin(theta);
                    for (int s = 0; s < stackCount; s++) {
                        double sy = foot.getY() + 0.1 + stackHeight * (double) s / (stackCount - 1);
                        Color sc = blend(PURPLE, CHAIN_GOLD, (double) s / (stackCount - 1));
                        w.spawnParticle(Particle.DUST, baseX, sy, baseZ, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(sc, 0.7f), true);
                    }
                }
            }
            // 35-50t: 中心三棱镜（height 6.0, radius 3.0, 旋转 0.15/t）
            if (tick >= 35) {
                double prismRotation = tick * 0.15;
                drawPrism(foot, prismRotation, 6.0, 3.0, PURPLE, 1.5f);
            }
            // 40-50t: 中心青色细环（半径 0.5）
            if (tick >= 40) {
                drawCircle(foot.clone().add(0, 0.5, 0), 0.5, 16, SOFT_CYAN, 0.8f, tick * 0.20);
            }
            // 45-50t: 钟面外环 30 颗粒子（紫金脉冲，强化"巨塔"感）
            if (tick >= 45) {
                double outerAngle = tick * 0.3;
                for (int i = 0; i < 30; i++) {
                    double theta = 2.0 * Math.PI * i / 30.0 + outerAngle;
                    double r = 5.5;
                    double px = foot.getX() + r * Math.cos(theta);
                    double pz = foot.getZ() + r * Math.sin(theta);
                    Color c = blend(PURPLE, CHAIN_GOLD, (i % 3) / 2.0);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.05, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(c, 0.9f), true);
                }
            }
            // 音效 4: 时针扫 (28t)
            if (tick == 28) {
                w.playSound(foot, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 2.5f, 0.4f);
            }
            // 音效 5: 涟漪 (50t)
            if (tick == 50) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
        }

        // === 阶段 4: 50-65t 时间涟漪（3 层 2.0→4.0 / 4.0→6.0 / 6.0→8.0 收缩） ===
        if (tick >= 50 && tick <= 65) {
            // 50-55t: 涟漪 1（半径 2.0→4.0 收缩，紫）
            if (tick <= 55) {
                double rp = (double) (tick - 50) / 5.0;
                double rippleR = 2.0 + 2.0 * rp;
                int segments = 48;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double px = foot.getX() + rippleR * Math.cos(theta);
                    double pz = foot.getZ() + rippleR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.05, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(PURPLE, 1.0f), true);
                }
            }
            // 55-60t: 涟漪 2（半径 4.0→6.0 收缩，金）
            else if (tick <= 60) {
                double rp = (double) (tick - 55) / 5.0;
                double rippleR = 4.0 + 2.0 * rp;
                int segments = 64;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double px = foot.getX() + rippleR * Math.cos(theta);
                    double pz = foot.getZ() + rippleR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.05, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(CHAIN_GOLD, 1.0f), true);
                }
            }
            // 60-65t: 涟漪 3（半径 6.0→8.0 收缩，橙）+ 36 条裂纹淡入
            else {
                double rp = (double) (tick - 60) / 5.0;
                double rippleR = 6.0 + 2.0 * rp;
                int segments = 80;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double px = foot.getX() + rippleR * Math.cos(theta);
                    double pz = foot.getZ() + rippleR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.05, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(ORANGE, 1.0f), true);
                }
                // 36 条裂纹淡入（60-65t，5 帧逐帧显示）
                double crackVisibility = 0.6 * (1.0 - (tick - 60) / 5.0);
                if (crackVisibility > 0.0) {
                    renderGroundCracks(foot, 36, 12, 12.0, crackVisibility, DEEP_PURPLE, 0.9f);
                }
            }
        }

        // === 阶段 5: 65-72t 时空撕裂 ===
        if (tick >= 65 && tick <= 72) {
            // 65-68t: 中心三棱镜暴升 7 格（紫光）
            if (tick <= 68) {
                double liftProgress = (double) (tick - 65) / 3.0;
                double prismY = foot.getY() + 7.0 * liftProgress;
                Location liftedCenter = new Location(w, foot.getX(), prismY, foot.getZ());
                drawPrism(liftedCenter, tick * 0.15, 6.0, 3.0, PURPLE, 1.5f);
            }
            // 65-67t: 3 层时空穹顶（撕裂时裂口边缘，紫金青渐变，3 层不同高度）
            if (tick >= 65 && tick <= 67) {
                double[] radii = new double[] { 3.0, 5.0, 7.0 };
                double[] heights = new double[] { 6.5, 7.0, 7.5 };
                Color[] colors = new Color[] {
                    PURPLE,
                    blend(PURPLE, CHAIN_GOLD, 0.5),
                    blend(CHAIN_GOLD, SOFT_CYAN, 0.3)
                };
                float[] sizes = new float[] { 1.4f, 1.3f, 1.2f };
                renderMultiSkyDome(foot, 3, radii, heights, colors, sizes);
            }
            // 68-72t: 顶部炸 200 粒紫金粒子 + 30 颗 PORTAL 粒子
            if (tick >= 68) {
                if (tick == 68) {
                    Location top = new Location(w, foot.getX(), foot.getY() + 7.0, foot.getZ());
                    for (int i = 0; i < 200; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 0.5 + Math.random() * 1.5;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        Color pc = Math.random() < 0.5 ? DEEP_PURPLE : CHAIN_GOLD;
                        w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(pc, 1.0f), true);
                    }
                    for (int i = 0; i < 30; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double r = Math.random() * 2.0;
                        double x = top.getX() + r * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(theta);
                        w.spawnParticle(Particle.PORTAL, x, top.getY() + Math.random(), z,
                            1, 0.2, 0.5, 0.2, 1.0, null, true);
                    }
                }
            }
            // 音效 6: 撕裂 (65t)
            if (tick == 65) {
                w.playSound(foot, Sound.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 3.0f, 0.5f);
            }
        }

        // === 阶段 6: 72-75t 收尾 ===
        if (tick >= 72 && tick <= 75) {
            // 72-74t: renderGroundCracks visibility 0.4→0.0
            if (tick <= 74) {
                double visibility = 0.4 * (1.0 - (tick - 72) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 12, 12.0, visibility, DEEP_PURPLE, 0.9f);
                }
            }
            // 74-75t: BLOCK_BEACON_DEACTIVATE + BLOCK_NOTE_BLOCK_BELL
            if (tick == 74) {
                w.playSound(foot, Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1.0f, 0.8f);
            } else if (tick == 75) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.2f);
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
        // v3.2 独有粒子 #1: REVERSE_PORTAL 时间倒流 (8/8 spell 独有)
        for (int i = 0; i < 15; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = 0.3 + Math.random() * 1.5;
            w.spawnParticle(Particle.REVERSE_PORTAL,
                head.getX() + r * Math.cos(angle), head.getY() + (Math.random() - 0.5) * 2.0, head.getZ() + r * Math.sin(angle),
                1, 0, 0, 0, 0.05, null, true);
        }
        // v3.2 独有粒子 #2: NAUTILUS 螺旋粒子 (时钟意象, 8/8 spell 独有)
        for (int i = 0; i < 8; i++) {
            double angle = 2 * Math.PI * i / 8;
            double r = 1.5;
            w.spawnParticle(Particle.NAUTILUS,
                head.getX() + r * Math.cos(angle), head.getY() + 0.2, head.getZ() + r * Math.sin(angle),
                1, 0, 0, 0, 0, null, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }

    // drawPrism - 三棱镜（中心 + 3 顶点 + 3 顶边 + 3 立柱 + 中环）
    private void drawPrism(Location center, double rotation, double height, double radius,
                           Color color, float size) {
        World w = center.getWorld();
        // 中心
        w.spawnParticle(Particle.DUST, center.getX(), center.getY(), center.getZ(), 1, 0, 0, 0, 0,
            new Particle.DustOptions(color, size), true);

        // 3 顶点（绕 Y 轴 120° 等分）
        Location[] vertices = new Location[3];
        for (int i = 0; i < 3; i++) {
            double theta = 2.0 * Math.PI * i / 3.0 + rotation;
            double vx = center.getX() + radius * Math.cos(theta);
            double vz = center.getZ() + radius * Math.sin(theta);
            vertices[i] = new Location(w, vx, center.getY(), vz);
        }
        // 3 顶边（两两相连）
        for (int i = 0; i < 3; i++) {
            int next = (i + 1) % 3;
            drawLine(vertices[i], vertices[next], 8, color, size * 0.9f);
        }
        // 3 立柱（顶点向上 height 格）
        for (int i = 0; i < 3; i++) {
            Location top = new Location(w, vertices[i].getX(), center.getY() + height, vertices[i].getZ());
            drawLine(vertices[i], top, 24, color, size * 0.9f);
        }
        // 3 顶边（顶部三角形）
        Location[] topVertices = new Location[3];
        for (int i = 0; i < 3; i++) {
            topVertices[i] = new Location(w, vertices[i].getX(), center.getY() + height, vertices[i].getZ());
        }
        for (int i = 0; i < 3; i++) {
            int next = (i + 1) % 3;
            drawLine(topVertices[i], topVertices[next], 8, color, size * 0.9f);
        }
        // 24 中环（高度方向每 1/24 高度一道）
        int ringSegments = 24;
        for (int r = 1; r < ringSegments; r++) {
            double ringY = center.getY() + height * (double) r / ringSegments;
            for (int i = 0; i < 3; i++) {
                double theta = 2.0 * Math.PI * i / 3.0 + rotation;
                double px = center.getX() + radius * Math.cos(theta);
                double pz = center.getZ() + radius * Math.sin(theta);
                w.spawnParticle(Particle.DUST, px, ringY, pz, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(color, size * 0.8f), true);
            }
        }
    }
}
