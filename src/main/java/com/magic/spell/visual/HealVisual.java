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
 * 治疗魔法阵 v3 震撼增强版 — 核心记忆点：<b>生命之树</b>
 *
 * <p>莲花台 + 6 瓣花 + <b>3 层树冠</b>（深绿/浅绿/金） + <b>生命之根</b>（6 道金枝从中心向上展开）
 * + <b>6 格治愈圣光柱</b></p>
 *
 * <p>6 阶段时序（共 70t / 3.5 秒）：
 * <ul>
 *   <li>0-10t: 冲击波开屏（白→金→绿，3 层 0→10 格）</li>
 *   <li>10-25t: 莲花台浮现（深绿 0.5→0.7 / 浅绿 0.9→1.1 / 金 1.3→1.5）</li>
 *   <li>25-40t: 6 瓣花绽放 + 4 精灵球轨道</li>
 *   <li>40-55t: 生命之树生长（6 格光柱 + 6 道金枝 + 30 叶绿粒子）</li>
 *   <li>55-65t: 治愈绽放（60 HEART + 中心白光 + 4 层穹顶）</li>
 *   <li>65-70t: 收尾（36 条裂纹 + 钟声 ×3 + 完成音效）</li>
 * </ul>
 *
 * <p>调色板：DEEP_GREEN / LIGHT_GREEN / GOLD / WHITE_GOLD</p>
 */
public class HealVisual extends SpellVisual {

    private static final Color DEEP_GREEN = Color.fromRGB(40, 120, 50);
    private static final Color LIGHT_GREEN = Color.fromRGB(120, 220, 100);
    private static final Color GOLD = Color.fromRGB(220, 180, 60);
    private static final Color WHITE_GOLD = Color.fromRGB(255, 240, 180);

    private static final int TOTAL_TICKS = 70;

    private final LivingEntity target;

    public HealVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 开屏预热：HAPPY_VILLAGER 上升 + 音效 1
        w.spawnParticle(Particle.HAPPY_VILLAGER, head, 30, 0.5, 0.5, 0.5, 1.0, null, true);
        w.playSound(head, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8f, 1.2f);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // === 阶段 1: 0-10t 冲击波开屏（白→金→绿，3 层） ===
        if (tick >= 1 && tick <= 9) {
            double shockProgress = (double) (tick - 1) / 9.0; // 0..1 跨 1-9t
            Color[] colors = new Color[] { WHITE_GOLD, GOLD, LIGHT_GREEN };
            renderShockwave(foot, 3, 10.0, shockProgress, colors);
        }

        // === 阶段 2: 10-25t 莲花台浮现（3 层） ===
        if (tick >= 10 && tick <= 25) {
            // 莲花台保持
            drawCircle(foot, 0.5, 12, DEEP_GREEN, 0.8f, tick * 0.10);
            // 第 2 层在 13-16t 半开（0.9→1.1）
            if (tick >= 13) {
                double lp = Math.min(1.0, (tick - 13) / 3.0);
                double r2 = 0.9 + 0.2 * lp;
                drawCircle(foot, r2, 16, blend(DEEP_GREEN, LIGHT_GREEN, lp), 0.9f, -tick * 0.14);
            }
            // 第 3 层在 16-20t 浮现（1.3→1.5）
            if (tick >= 16) {
                double lp = Math.min(1.0, (tick - 16) / 4.0);
                double r3 = 1.3 + 0.2 * lp;
                drawCircle(foot, r3, 20, blend(LIGHT_GREEN, GOLD, lp), 1.0f, tick * 0.18);
            }
            // 20-25t 全开 + 4 颗 HAPPY_VILLAGER 闪光
            if (tick >= 20 && tick % 2 == 0) {
                for (int i = 0; i < 4; i++) {
                    double theta = Math.PI / 4 + Math.PI / 2 * i;
                    double x = foot.getX() + 1.5 * Math.cos(theta);
                    double z = foot.getZ() + 1.5 * Math.sin(theta);
                    w.spawnParticle(Particle.HAPPY_VILLAGER,
                        x, foot.getY() + 0.5, z, 2, 0.1, 0.1, 0.1, 0.05, null, true);
                }
            }
            // 音效 2: 莲花台浮现（10t）
            if (tick == 10) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0f, 1.5f);
            }
        }

        // === 阶段 3: 25-40t 6 瓣花绽放 + 4 精灵球轨道 ===
        if (tick >= 25 && tick <= 40) {
            // 莲花台保持
            drawCircle(foot, 0.5, 12, DEEP_GREEN, 0.8f, tick * 0.10);
            drawCircle(foot, 1.1, 16, LIGHT_GREEN, 0.9f, -tick * 0.14);
            drawCircle(foot, 1.5, 20, GOLD, 1.0f, tick * 0.18);

            // 6 瓣花第一波（25-30t，每瓣 4 颗粒子）
            // 6 瓣花第二波（30-35t，每瓣 6 颗粒子，旋转 60°/t）
            // 6 瓣花第三波（35-40t 维持）
            int petals = 6;
            double petalRadius = 1.7;
            double petalAngle = tick * Math.PI / 30.0; // 60°/t = π/3 per tick
            int petalsPerFrame;
            if (tick <= 30) {
                petalsPerFrame = 4;
            } else if (tick <= 35) {
                petalsPerFrame = 6;
            } else {
                petalsPerFrame = 4;
            }
            for (int i = 0; i < petals; i++) {
                double theta = 2.0 * Math.PI * i / petals + petalAngle;
                double px = foot.getX() + petalRadius * Math.cos(theta);
                double pz = foot.getZ() + petalRadius * Math.sin(theta);
                // 中心粒子
                w.spawnParticle(Particle.DUST, px, foot.getY() + 0.1, pz, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(LIGHT_GREEN, 1.0f), true);
                // 横向偏移粒子（花瓣宽度感）
                double tx = Math.cos(theta + Math.PI / 2);
                double tz = Math.sin(theta + Math.PI / 2);
                for (int p = 0; p < petalsPerFrame; p++) {
                    double off = 0.15 * (p - petalsPerFrame / 2.0);
                    w.spawnParticle(Particle.DUST,
                        px + off * tx, foot.getY() + 0.1, pz + off * tz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(blend(LIGHT_GREEN, GOLD, (double) p / petalsPerFrame), 0.7f), true);
                }
            }

            // 4 精灵球轨道（35-40t 渲染）
            if (tick >= 35) {
                int sprites = 4;
                for (int i = 0; i < sprites; i++) {
                    double orbit = tick * 0.35 + Math.PI * 2 * i / sprites;
                    double orbX = foot.getX() + 1.5 * Math.cos(orbit);
                    double orbZ = foot.getZ() + 1.5 * Math.sin(orbit);
                    Color orbColor = blend(LIGHT_GREEN, GOLD, phase);
                    w.spawnParticle(Particle.ENTITY_EFFECT,
                        orbX, foot.getY() + 0.3, orbZ, 1, 0, 0, 0, 0, orbColor, true);
                }
            }

            // 音效 3: 6 瓣花（25t）
            if (tick == 25) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
        }

        // === 阶段 4: 40-55t 生命之树生长 ===
        if (tick >= 40 && tick <= 55) {
            // 莲花台保持
            drawCircle(foot, 0.5, 12, DEEP_GREEN, 0.8f, tick * 0.10);
            drawCircle(foot, 1.1, 16, LIGHT_GREEN, 0.9f, -tick * 0.14);
            drawCircle(foot, 1.5, 20, GOLD, 1.0f, tick * 0.18);

            // 40-45t: 中心升 6 格绿色光柱（半径 0.4，30 段 GREEN→GOLD）
            if (tick >= 40 && tick <= 45) {
                double pillarProgress = (double) (tick - 40) / 5.0;
                double pillarHeight = 6.0 * pillarProgress;
                Color pillarColor = blend(LIGHT_GREEN, GOLD, pillarProgress);
                // 用 DUST 画一根垂直柱
                int segments = 30;
                for (int i = 0; i <= segments; i++) {
                    double t = (double) i / segments;
                    if (t > pillarProgress) break;
                    double y = foot.getY() + 6.0 * t;
                    // 中心 + 4 角
                    w.spawnParticle(Particle.DUST, foot.getX(), y, foot.getZ(), 1, 0, 0, 0, 0,
                        new Particle.DustOptions(pillarColor, 0.9f), true);
                }
            }

            // 45-50t: 6 道金枝从中心向上展开（高度 5.0，每道 20 段）
            if (tick >= 45 && tick <= 50) {
                double branchProgress = (double) (tick - 45) / 5.0;
                int branches = 6;
                for (int b = 0; b < branches; b++) {
                    double theta = 2.0 * Math.PI * b / branches;
                    double endX = foot.getX() + 1.5 * Math.cos(theta) * branchProgress;
                    double endZ = foot.getZ() + 1.5 * Math.sin(theta) * branchProgress;
                    double endY = foot.getY() + 5.0 * branchProgress;
                    Location branchTip = new Location(w, endX, endY, endZ);
                    Location branchRoot = new Location(w, foot.getX(), foot.getY() + 0.5, foot.getZ());
                    drawLine(branchRoot, branchTip, 20, GOLD, 1.0f);
                }
            }

            // 50-55t: 30 片叶绿粒子（HAPPY_VILLAGER）从树冠飘落
            if (tick >= 50) {
                if (tick % 2 == 0) {
                    for (int i = 0; i < 30; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double r = 1.0 + Math.random() * 1.0;
                        double y = foot.getY() + 4.5 - Math.random() * 2.0;
                        w.spawnParticle(Particle.HAPPY_VILLAGER,
                            foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                            1, 0, -0.1, 0, 0.1, null, true);
                    }
                }
            }

            // 音效 4: 生命之树（40t）
            if (tick == 40) {
                w.playSound(foot, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.5f);
            }
        }

        // === 阶段 5: 55-65t 治愈绽放 ===
        if (tick >= 55 && tick <= 65) {
            // 莲花台淡出
            double fadeT = Math.min(1.0, (tick - 55) / 10.0);
            Color c0 = blend(DEEP_GREEN, WHITE_GOLD, fadeT);
            Color c1 = blend(LIGHT_GREEN, WHITE_GOLD, fadeT);
            Color c2 = blend(GOLD, WHITE_GOLD, fadeT);
            drawCircle(foot, 0.5, 12, c0, 0.8f, 0);
            drawCircle(foot, 1.1, 16, c1, 0.9f, 0);
            drawCircle(foot, 1.5, 20, c2, 1.0f, 0);

            // 55-58t: 顶部爆 60 颗 HEART（半径 1.0→3.0 球壳）
            if (tick >= 55 && tick <= 58) {
                if (tick == 55) {
                    for (int i = 0; i < 60; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 1.0 + Math.random() * 2.0;
                        double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = foot.getY() + 1.0 + r * Math.cos(phi);
                        w.spawnParticle(Particle.HEART, x, y, z, 1, 0, 0.2, 0, 0.05, null, true);
                    }
                }
            }

            // 58-62t: 中心白光（BLAST 实心球，0.5→1.5 球壳）
            if (tick >= 58 && tick <= 62) {
                double lightProgress = (double) (tick - 58) / 4.0;
                double lightR = 0.5 + 1.0 * lightProgress;
                for (int i = 0; i < 100; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double x = foot.getX() + lightR * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + lightR * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + lightR * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(WHITE_GOLD, 1.2f), true);
                }
            }

            // 62-65t: 4 层穹顶（0.5→6.0 渐变）
            if (tick >= 62 && tick <= 65) {
                double[] radii = new double[] { 0.5, 1.5, 3.0, 6.0 };
                double[] heights = new double[] { 0.5, 1.0, 1.5, 2.0 };
                Color[] colors = new Color[] {
                    blend(WHITE_GOLD, GOLD, 0.0),
                    blend(WHITE_GOLD, GOLD, 0.3),
                    blend(WHITE_GOLD, LIGHT_GREEN, 0.6),
                    blend(GOLD, LIGHT_GREEN, 0.9)
                };
                float[] sizes = new float[] { 1.0f, 1.1f, 1.2f, 1.3f };
                renderMultiSkyDome(foot.add(0, 0.5, 0), 4, radii, heights, colors, sizes);
            }

            // 音效 5: 治愈绽放（55t）
            if (tick == 55) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.2f);
            }
        }

        // === 阶段 6: 65-70t 收尾 ===
        if (tick >= 65 && tick <= 70) {
            // 65-67t: renderGroundCracks（36 条，maxRadius 8.0，visibility 0.6→0.0）
            if (tick <= 67) {
                double visibility = 0.6 * (1.0 - (tick - 65) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 30, 8.0, visibility, blend(LIGHT_GREEN, GOLD, phase), 0.9f);
                }
            }

            // 67-70t: 钟声 × 3（升调 0.8→1.0→1.2）+ 完成
            if (tick == 65) {
                // 差异化打磨 v3.1: 加 BLOCK_BEACON_POWER_SELECT(治愈圣化) 替代纯钟声
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
                w.playSound(foot, Sound.BLOCK_BEACON_POWER_SELECT, SoundCategory.BLOCKS, 0.6f, 1.2f);
            } else if (tick == 68) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            } else if (tick == 70) {
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 2.0f);
                w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 终场治愈 HEART
        w.spawnParticle(Particle.HEART, head, 10, 0.3, 0.3, 0.3, 0.5, null, true);
        // v3.2 独有粒子 #1: 樱花瓣飘落 (CHERRY_LEAVES, 8/8 spell 独有)
        for (int i = 0; i < 12; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = 0.5 + Math.random() * 1.5;
            double x = head.getX() + r * Math.cos(angle);
            double z = head.getZ() + r * Math.sin(angle);
            w.spawnParticle(Particle.CHERRY_LEAVES, x, head.getY() + 1.5 + Math.random() * 0.5, z, 1, 0, -0.1, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: 萤火虫 (GLOW, 8/8 spell 独有)
        for (int i = 0; i < 8; i++) {
            double angle = 2 * Math.PI * i / 8;
            double r = 1.0 + Math.random() * 0.5;
            w.spawnParticle(Particle.GLOW,
                head.getX() + r * Math.cos(angle), head.getY() + 0.3 + Math.random() * 0.4, head.getZ() + r * Math.sin(angle),
                1, 0, 0.05, 0, 0, null, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
