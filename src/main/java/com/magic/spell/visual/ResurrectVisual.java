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
 * 不灭魔法阵 v3 震撼增强版 — 核心记忆点：<b>凤凰涅槃</b>
 *
 * <p><b>凤凰开屏</b>（4 层冲击波 + LAVA 喷涌）+ <b>莲花台</b>（4 层圆盘）
 * + <b>6 道金羽</b>（高度 10.0，每道 50 段，旋转脉动）
 * + <b>100 格凤凰柱</b>（renderPillar，最长，最显眼的核心记忆点）
 * + <b>500 HEART 顶爆</b> + <b>4 层穹顶</b>（renderMultiSkyDome，radius 1→8）
 * + <b>12 道彩虹光束</b> + <b>36×12 裂纹</b>（renderGroundCracks）</p>
 *
 * <p>7 阶段时序（共 80t / 4.0 秒，最长）：</p>
 * <ul>
 *   <li>0-12t: 凤凰开屏（30 LAVA + 4 层冲击波 0→4 格 + 莲花台锚点）</li>
 *   <li>12-28t: 莲花台浮现（4 层：DEEP_RED / BLOOD_RED / FIRE_ORANGE / GOLD，r=0.5→2.0）</li>
 *   <li>28-45t: 6 道金羽展开（高度 10.0，每道 50 段 + 旋转 + 脉动）</li>
 *   <li>45-65t: <b>100 格凤凰柱</b>（renderPillar 200 段 + 500 HEART 顶爆 + 4 层穹顶 1→8 格）</li>
 *   <li>65-75t: 凤凰展翅（12 道彩虹光束 + 36 条裂纹 r=12）</li>
 *   <li>75-80t: 收尾（PHANTOM_AMBIENT + 钟声 ×3 + EXPLODE + 裂纹淡出）</li>
 * </ul>
 *
 * <p>调色板：DEEP_RED / BLOOD_RED / FIRE_ORANGE / GOLD（凤凰火羽色调）</p>
 *
 * <p>粒子峰值：阶段 4（100 格凤凰柱）≈ <b>2800 粒/t</b>（含 renderPillar 100 段外推触发 ~400 段轴+螺旋+横环），v3.3 修复 F1 后回归 ~900</p>
 */
public class ResurrectVisual extends SpellVisual {

    // ========== 调色板（火凤凰） ==========
    private static final Color DEEP_RED = Color.fromRGB(100, 10, 10);
    private static final Color BLOOD_RED = Color.fromRGB(180, 0, 0);
    private static final Color FIRE_ORANGE = Color.fromRGB(255, 140, 40);
    private static final Color GOLD = Color.fromRGB(220, 180, 60);

    // 辅助色
    private static final Color WHITE_GOLD = Color.fromRGB(255, 240, 180);
    private static final Color WHITE = Color.fromRGB(255, 255, 255);

    // 彩虹 7 色（凤凰展翅）
    private static final Color RAINBOW_RED = Color.fromRGB(220, 30, 30);
    private static final Color RAINBOW_ORANGE = Color.fromRGB(255, 130, 30);
    private static final Color RAINBOW_YELLOW = Color.fromRGB(255, 230, 50);
    private static final Color RAINBOW_GREEN = Color.fromRGB(80, 200, 80);
    private static final Color RAINBOW_CYAN = Color.fromRGB(60, 180, 220);
    private static final Color RAINBOW_BLUE = Color.fromRGB(60, 100, 220);
    private static final Color RAINBOW_PURPLE = Color.fromRGB(180, 60, 220);

    private static final int TOTAL_TICKS = 80;

    // 6 道金羽几何参数
    private static final int FEATHER_COUNT = 6;
    private static final double FEATHER_LENGTH = 10.0;
    private static final int FEATHER_SEGMENTS = 50;

    // 100 格凤凰柱参数
    private static final double PHOENIX_HEIGHT = 100.0;
    private static final double PHOENIX_RADIUS = 0.6;
    private static final int PHOENIX_SEGMENTS = 100;

    private final LivingEntity target;

    public ResurrectVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 0t: 30 颗 LAVA 中心喷涌 + 凤凰尖啸（PHANTOM_AMBIENT）
        w.spawnParticle(Particle.LAVA, head, 30, 0.5, 0.5, 0.5, 0.05, null, true);
        w.playSound(head, Sound.ENTITY_PHANTOM_AMBIENT, SoundCategory.HOSTILE, 1.0f, 1.0f);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // ====================================================
        // 阶段 1: 0-12t 凤凰开屏
        // ====================================================
        if (tick >= 0 && tick <= 12) {
            // 0-3t: 30 颗 LAVA 中心喷涌（onStart 已放 30 颗，tick 1-3 补充）
            if (tick >= 1 && tick <= 3) {
                w.spawnParticle(Particle.LAVA, foot.getX(), foot.getY() + 0.5, foot.getZ(),
                    10, 0.3, 0.3, 0.3, 0.02, null, true);
            }
            // 4-7t: 4 层冲击波（DEEP_RED → BLOOD_RED → FIRE_ORANGE → GOLD）0→4 格
            if (tick >= 4 && tick <= 7) {
                double sp = (double) (tick - 4) / 3.0;
                Color[] colors = new Color[] { DEEP_RED, BLOOD_RED, FIRE_ORANGE, GOLD };
                renderShockwave(foot, 4, 4.0, sp, colors);
            }
            // 8-12t: 莲花台底部锚点（3 个金色小圆点，r=0.3）
            if (tick >= 8 && tick <= 12) {
                for (int i = 0; i < 3; i++) {
                    double theta = 2.0 * Math.PI * i / 3.0;
                    double ax = foot.getX() + 0.3 * Math.cos(theta);
                    double az = foot.getZ() + 0.3 * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 0.8f), true);
                }
            }
        }

        // ====================================================
        // 阶段 2: 12-28t 莲花台浮现（4 层）
        // ====================================================
        if (tick >= 12 && tick <= 28) {
            // 12-15t: 第 1 层（DEEP_RED，半径 0.5→0.7）
            if (tick <= 15) {
                double lp = (double) (tick - 12) / 3.0;
                double r = 0.5 + 0.2 * lp;
                drawCircle(foot, r, 12, DEEP_RED, 0.8f, tick * 0.10);
            }
            // 15-18t: 第 2 层（BLOOD_RED，半径 0.9→1.1）
            if (tick >= 15) {
                double lp = Math.min(1.0, (tick - 15) / 3.0);
                double r = 0.9 + 0.2 * lp;
                drawCircle(foot, r, 16, BLOOD_RED, 0.9f, -tick * 0.14);
            }
            // 18-21t: 第 3 层（FIRE_ORANGE，半径 1.3→1.5）
            if (tick >= 18) {
                double lp = Math.min(1.0, (tick - 18) / 3.0);
                double r = 1.3 + 0.2 * lp;
                drawCircle(foot, r, 20, FIRE_ORANGE, 1.0f, tick * 0.18);
            }
            // 21-25t: 第 4 层（GOLD，半径 1.8→2.0）
            if (tick >= 21) {
                double lp = Math.min(1.0, (tick - 21) / 4.0);
                double r = 1.8 + 0.2 * lp;
                drawCircle(foot, r, 24, GOLD, 1.0f, -tick * 0.22);
            }
            // 25-28t: 莲花台全开 + 30 颗 LAVA 上涌
            if (tick == 25) {
                for (int i = 0; i < 30; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = 0.5 + Math.random() * 0.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + r * Math.cos(phi);
                    w.spawnParticle(Particle.LAVA, x, y, z, 1, 0, 0.1, 0, 0.0, null, true);
                }
            }
            // 音效 2: 莲花台浮现（12t）
            if (tick == 12) {
                w.playSound(foot, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 2.5f, 0.4f);
            }
        }

        // ====================================================
        // 阶段 3: 28-45t 6 道金羽展开（高度 10.0，每道 50 段 + 旋转 + 脉动）
        // ====================================================
        if (tick >= 28 && tick <= 45) {
            double featherRotation = tick * 0.087; // 5°/t ≈ 0.087 rad/t
            double featherLen;
            if (tick <= 38) {
                featherLen = FEATHER_LENGTH;
            } else {
                // 38-45t: 6 道金羽脉动（高度 8.0→10.0→8.0）
                double pulseT = (tick - 38) / 7.0;
                featherLen = 8.0 + 2.0 * Math.sin(pulseT * Math.PI);
            }
            for (int f = 0; f < FEATHER_COUNT; f++) {
                double theta = 2.0 * Math.PI * f / FEATHER_COUNT + featherRotation;
                double ex = foot.getX() + 1.5 * Math.cos(theta);
                double ez = foot.getZ() + 1.5 * Math.sin(theta);
                Location tip = new Location(w, ex, foot.getY() + featherLen, ez);
                Location root = new Location(w, foot.getX(), foot.getY() + 0.5, foot.getZ());
                // 金羽主体：DEEP_RED → BLOOD_RED → FIRE_ORANGE → GOLD 渐变（根部到尖端）
                for (int s = 0; s <= FEATHER_SEGMENTS; s++) {
                    double t = (double) s / FEATHER_SEGMENTS;
                    Color featherColor;
                    if (t < 0.33) {
                        featherColor = blend(DEEP_RED, BLOOD_RED, t / 0.33);
                    } else if (t < 0.66) {
                        featherColor = blend(BLOOD_RED, FIRE_ORANGE, (t - 0.33) / 0.33);
                    } else {
                        featherColor = blend(FIRE_ORANGE, GOLD, (t - 0.66) / 0.34);
                    }
                    w.spawnParticle(Particle.DUST,
                        root.getX() + (tip.getX() - root.getX()) * t,
                        root.getY() + (tip.getY() - root.getY()) * t,
                        root.getZ() + (tip.getZ() - root.getZ()) * t,
                        1, 0, 0, 0, 0,
                        new Particle.DustOptions(featherColor, 1.0f), true);
                }
            }
            // 音效 3: 金羽 1 (28t)
            if (tick == 28) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
            // 音效 4: 金羽 2 (38t)
            if (tick == 38) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.2f);
            }
        }

        // ====================================================
        // 阶段 4: 45-65t 100 格凤凰柱 + 500 HEART 顶爆 + 4 层穹顶
        // ★ 核心记忆点：用 renderPillar 画 100 格凤凰柱（最长，最显眼）
        // ====================================================
        if (tick >= 45 && tick <= 65) {
            // 45-50t: 100 格凤凰柱（renderPillar 100 段螺旋上升）
            if (tick <= 50) {
                // 用基类 renderPillar 实现 100 格高耸光柱（红色→金色渐变）
                Color pillarColor = blend(BLOOD_RED, GOLD, (double) (tick - 45) / 5.0);
                renderPillar(foot, PHOENIX_HEIGHT, PHOENIX_RADIUS, pillarColor, 1.0f, 0.3);
                // 额外补充：沿柱身加密集金白光点（增加粒子密度到 900/t 峰值）
                for (int i = 0; i < PHOENIX_SEGMENTS; i++) {
                    double t = (double) i / PHOENIX_SEGMENTS;
                    double y = foot.getY() + PHOENIX_HEIGHT * t;
                    // 4 个相位偏移的螺旋点（让柱身视觉上"燃烧"）
                    for (int phi = 0; phi < 4; phi++) {
                        double angle = t * Math.PI * 8 + Math.PI / 2 * phi;
                        double r = PHOENIX_RADIUS * 1.4;
                        double x = foot.getX() + r * Math.cos(angle);
                        double z = foot.getZ() + r * Math.sin(angle);
                        Color c = (i % 4 == 0) ? WHITE_GOLD : pillarColor;
                        w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(c, 0.7f), true);
                    }
                    // 中心轴偶发亮点
                    if (i % 5 == 0) {
                        w.spawnParticle(Particle.DUST, foot.getX(), y, foot.getZ(), 1, 0, 0, 0, 0,
                            new Particle.DustOptions(WHITE_GOLD, 1.2f), true);
                    }
                }
            }
            // 50-55t: 顶端炸 500 颗 HEART（半径 1.0→5.0 球壳）
            else if (tick <= 55) {
                if (tick == 50) {
                    Location top = new Location(w, foot.getX(), foot.getY() + PHOENIX_HEIGHT, foot.getZ());
                    for (int i = 0; i < 500; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 1.0 + Math.random() * 4.0;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        w.spawnParticle(Particle.HEART, x, y, z, 1, 0, 0.2, 0, 0.05, null, true);
                    }
                }
                // 51-55t: 持续绽放 HEART 余韵（每 tick 30 颗）
                else {
                    Location top = new Location(w, foot.getX(), foot.getY() + PHOENIX_HEIGHT, foot.getZ());
                    for (int i = 0; i < 30; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 2.0 + Math.random() * 3.0;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        w.spawnParticle(Particle.HEART, x, y, z, 1, 0, 0.1, 0, 0.02, null, true);
                    }
                }
            }
            // 55-65t: 4 层穹顶（金→白渐变，radius 1.0→8.0）— 用 renderMultiSkyDome
            else {
                double[] radii = new double[] { 1.0, 3.0, 5.0, 8.0 };
                double[] heights = new double[] { 1.0, 1.5, 2.0, 2.5 };
                Color[] colors = new Color[] {
                    GOLD,
                    blend(GOLD, FIRE_ORANGE, 0.4),
                    blend(FIRE_ORANGE, WHITE_GOLD, 0.7),
                    WHITE
                };
                float[] sizes = new float[] { 1.0f, 1.1f, 1.2f, 1.3f };
                renderMultiSkyDome(foot.clone().add(0, 0.5, 0), 4, radii, heights, colors, sizes);
                // 56-65t: 持续烘托圣光余韵（中心缓慢上升的火羽粒子）
                if (tick % 2 == 0) {
                    for (int i = 0; i < 20; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double r = 0.5 + Math.random() * 1.5;
                        double y = foot.getY() + Math.random() * 3.0;
                        w.spawnParticle(Particle.DUST,
                            foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                            1, 0, 0.05, 0, 0.02,
                            new Particle.DustOptions(blend(FIRE_ORANGE, GOLD, Math.random()), 0.8f), true);
                    }
                }
            }
            // 音效 5: 圣光柱 (45t)
            if (tick == 45) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            }
        }

        // ====================================================
        // 阶段 5: 65-75t 凤凰展翅（12 道彩虹光束 + 36 条裂纹 r=12）
        // ====================================================
        if (tick >= 65 && tick <= 75) {
            // 65-70t: 12 道彩虹光束（红橙黄绿青蓝紫，从中心向外 8.0 格）
            if (tick <= 70) {
                // v3.3 修复 P2 M3: 12 道彩虹光束补 RED 对称 (原镜像缺 RED)
                Color[] rainbow = new Color[] {
                    RAINBOW_RED, RAINBOW_ORANGE, RAINBOW_YELLOW, RAINBOW_GREEN,
                    RAINBOW_CYAN, RAINBOW_BLUE, RAINBOW_PURPLE,
                    RAINBOW_PURPLE, RAINBOW_BLUE, RAINBOW_CYAN, RAINBOW_GREEN, RAINBOW_RED
                };
                for (int b = 0; b < 12; b++) {
                    double theta = 2.0 * Math.PI * b / 12.0;
                    double ex = foot.getX() + 8.0 * Math.cos(theta);
                    double ez = foot.getZ() + 8.0 * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 1.0, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 1.0, foot.getZ());
                    drawLine(root, tip, 8, rainbow[b], 1.2f);
                }
                // 65-70t: 12 道彩虹光束上方再加 6 颗火羽（凤凰展翅意象）
                if (tick % 2 == 0) {
                    for (int b = 0; b < 12; b++) {
                        double theta = 2.0 * Math.PI * b / 12.0;
                        double r = 4.0;
                        double y = foot.getY() + 1.0 + Math.sin(tick * 0.5 + b) * 0.3;
                        w.spawnParticle(Particle.DUST,
                            foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                            1, 0, 0, 0, 0,
                            new Particle.DustOptions(blend(FIRE_ORANGE, GOLD, (double) b / 12), 1.0f), true);
                    }
                }
            }
            // 70-75t: renderGroundCracks（36 条 × 12 段，maxRadius 12.0, visibility 0.6, WHITE_GOLD）
            else {
                if (tick == 70) {
                    renderGroundCracks(foot, 36, 30, 12.0, 0.6, WHITE_GOLD, 0.9f);
                } else {
                    double visibility = 0.5 * (1.0 - (tick - 70) / 5.0);
                    if (visibility > 0.0) {
                        renderGroundCracks(foot, 36, 30, 12.0, visibility, WHITE_GOLD, 0.9f);
                    }
                }
            }
            // 音效 6: 凤凰展翅 (65t)
            if (tick == 65) {
                w.playSound(foot, Sound.ENTITY_PHANTOM_AMBIENT, SoundCategory.HOSTILE, 1.0f, 1.0f);
            }
        }

        // ====================================================
        // 阶段 6: 75-80t 收尾（PHANTOM_AMBIENT + 钟声 ×3 + EXPLODE + 裂纹淡出）
        // ====================================================
        if (tick >= 75 && tick <= 80) {
            // 75t: PHANTOM_AMBIENT
            if (tick == 75) {
                w.playSound(foot, Sound.ENTITY_PHANTOM_AMBIENT, SoundCategory.HOSTILE, 1.0f, 1.0f);
            }
            // 钟声 × 3（升调 1.0 → 1.2 → 1.5）
            if (tick == 75) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            } else if (tick == 76) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.2f);
            } else if (tick == 77) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            }
            // 77-80t: ENTITY_GENERIC_EXPLODE（凤凰尖啸）+ UI_TOAST
            if (tick == 77) {
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0f, 0.5f);
            } else if (tick == 79) {
                w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            // 75-77t: 裂纹淡出
            if (tick <= 77) {
                double visibility = 0.6 * (1.0 - (tick - 75) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 30, 12.0, visibility, WHITE_GOLD, 0.9f);
                }
            }
            // 77-80t: 终场余韵 HEART
            if (tick == 78) {
                Location head = target.getLocation().add(0, 1.5, 0);
                w.spawnParticle(Particle.HEART, head, 15, 0.4, 0.4, 0.4, 0.05, null, true);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 终场 HEART 余韵（凤凰涅槃重生）
        w.spawnParticle(Particle.HEART, head, 20, 0.3, 0.3, 0.3, 0.5, null, true);
        // v3.2 独有粒子 #1: ASH 灰烬飘散 (凤凰涅槃的"灰", 8/8 spell 独有)
        for (int i = 0; i < 18; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = Math.random() * 2.0;
            w.spawnParticle(Particle.ASH,
                head.getX() + r * Math.cos(angle), head.getY() - 0.5 - Math.random() * 0.5, head.getZ() + r * Math.sin(angle),
                1, 0, 0.08 + Math.random() * 0.05, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: FIREWORKS_SPARK 金红羽毛 (凤凰羽毛轨迹, 8/8 spell 独有 - 与 Give 的金色区分)
        for (int i = 0; i < 12; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = 0.5 + Math.random() * 1.0;
            w.spawnParticle(Particle.FIREWORK,
                head.getX() + r * Math.cos(angle), head.getY() + 1.0 + Math.random() * 0.5, head.getZ() + r * Math.sin(angle),
                1, 0, -0.04, 0, 0, null, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
