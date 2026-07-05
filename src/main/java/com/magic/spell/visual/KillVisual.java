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
 * 灭杀魔法阵 v3 震撼增强版 — 核心记忆点：<b>凋灵骷髅王</b>
 *
 * <p>3 棱镜组合（绕中心旋转）+ 凋灵头颅粒子 + <b>30 格凋灵柱</b> + 4 层冲击波（白→红+青延迟）</p>
 *
 * <p>6 阶段时序（共 70t / 3.5 秒）：
 * <ul>
 *   <li>0-10t: 暗黑开屏（黑雾 + 36 条裂纹淡入 + 4 层冲击波）</li>
 *   <li>10-25t: 3 棱镜轨道（radius 4.0, height 6.0, size 1.6f）</li>
 *   <li>25-40t: 凋灵柱升起（30 格黑紫光柱 + 凋灵头颅 + 12 颗头骨）</li>
 *   <li>40-55t: 灭杀爆发（200 LARGE_SMOKE + 500 DUST + 能量球）</li>
 *   <li>55-65t: 4 层冲击波（白→红+青延迟，8/12/16/20）</li>
 *   <li>65-70t: 收尾（WitherDeath + 钟声 + 裂纹淡出）</li>
 * </ul>
 *
 * <p>调色板：DARK_RED / BLOOD_RED / BLACK_RED / DARK_GRAY</p>
 */
public class KillVisual extends SpellVisual {

    private static final Color DARK_RED = Color.fromRGB(100, 10, 10);
    private static final Color BLOOD_RED = Color.fromRGB(180, 0, 0);
    private static final Color BLACK_RED = Color.fromRGB(40, 0, 0);
    private static final Color DARK_GRAY = Color.fromRGB(40, 40, 40);
    private static final Color DARK_PURPLE = Color.fromRGB(60, 0, 80);

    private static final int TOTAL_TICKS = 70;

    private final LivingEntity target;

    public KillVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 音效 1: WITHER_SPAWN（0t）
        w.playSound(head, Sound.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.6f, 0.5f);
        // 0-3t: 30 颗 LARGE_SMOKE 黑雾从中心喷涌
        for (int i = 0; i < 30; i++) {
            double theta = 2.0 * Math.PI * Math.random();
            double r = Math.random() * 1.5;
            double x = head.getX() + r * Math.cos(theta);
            double z = head.getZ() + r * Math.sin(theta);
            w.spawnParticle(Particle.LARGE_SMOKE, x, head.getY(), z, 1, 0, 0.3, 0, 0.05, null, true);
        }
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // === 阶段 1: 0-10t 暗黑开屏 ===
        // 4-7t: renderGroundCracks（36 条，maxRadius 12.0, visibility 0.6, BLACK_RED）
        if (tick >= 4 && tick <= 7) {
            double visibility = 0.6;
            renderGroundCracks(foot, 36, 30, 12.0, visibility, BLACK_RED, 1.0f);
        }
        // 8-10t: 4 层冲击波（黑红）0→4 格
        if (tick >= 8 && tick <= 10) {
            double shockProgress = (double) (tick - 8) / 3.0;
            Color[] colors = new Color[] { DARK_GRAY, DARK_RED, BLOOD_RED, BLACK_RED };
            renderShockwave(foot, 4, 4.0, shockProgress, colors);
        }

        // === 阶段 2: 10-25t 3 棱镜轨道 ===
        if (tick >= 10 && tick <= 25) {
            // 3 个三棱镜绕中心轨道旋转（orbitR=4.0, angle=t*0.18）
            int prisms = 3;
            double orbitR = 4.0;
            double prismAngle = tick * 0.18;
            double prismHeight = 6.0;
            double prismRadius = 2.0;
            for (int p = 0; p < prisms; p++) {
                double orbitTheta = 2.0 * Math.PI * p / prisms + prismAngle;
                double cx = foot.getX() + orbitR * Math.cos(orbitTheta);
                double cz = foot.getZ() + orbitR * Math.sin(orbitTheta);
                Location prismCenter = new Location(w, cx, foot.getY() + 0.2, cz);
                drawPrismFull(prismCenter, prismAngle + p * Math.PI / 3, prismHeight, prismRadius, BLOOD_RED, 1.6f);
            }
            // 音效 2: BEACON_AMBIENT（10t）
            if (tick == 10) {
                w.playSound(foot, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 2.5f, 0.4f);
            }
        }

        // === 阶段 3: 25-40t 凋灵柱升起 ===
        if (tick >= 25 && tick <= 40) {
            // 25-30t: 中心 30 格黑紫光柱（半径 0.5，60 段）
            if (tick >= 25 && tick <= 30) {
                double pillarProgress = (double) (tick - 25) / 5.0;
                // 用 renderPillar 实现（基类 v3 新工具）
                Color pillarColor = blend(BLACK_RED, DARK_PURPLE, pillarProgress);
                renderPillar(foot, 30.0 * pillarProgress, 0.5, pillarColor, 1.0f, 0.2);
            }
            // 30-35t: 凋灵头颅粒子（SOUL_FIRE_FLAME × 30，绕柱旋转）
            if (tick >= 30 && tick <= 35) {
                int skulls = 30;
                double rotAngle = tick * 0.25;
                for (int i = 0; i < skulls; i++) {
                    double theta = 2.0 * Math.PI * i / skulls + rotAngle;
                    double r = 1.5;
                    double y = foot.getY() + 5.0 + Math.sin(i * 0.5) * 1.5;
                    w.spawnParticle(Particle.SOUL_FIRE_FLAME,
                        foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                        1, 0, 0, 0, 0, null, true);
                }
            }
            // 35-40t: 12 颗凋灵头骨粒子（半径 1.5 球壳）
            if (tick >= 35 && tick <= 40) {
                if (tick % 2 == 0) {
                    for (int i = 0; i < 12; i++) {
                        double theta = 2.0 * Math.PI * i / 12 + tick * 0.1;
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 1.5;
                        double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = foot.getY() + 5.0 + r * Math.cos(phi);
                        w.spawnParticle(Particle.SOUL_FIRE_FLAME, x, y, z, 1, 0, 0, 0, 0, null, true);
                    }
                }
            }
            // 音效 3: LIGHTNING_BOLT_THUNDER（25t）
            if (tick == 25) {
                w.playSound(foot, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 8.0f, 0.7f);
            }
        }

        // === 阶段 4: 40-55t 灭杀爆发 ===
        if (tick >= 40 && tick <= 55) {
            // 40-45t: 200 颗 LARGE_SMOKE 中心爆裂
            if (tick >= 40 && tick <= 45 && tick % 2 == 0) {
                int count = (tick == 40) ? 200 : 80;
                for (int i = 0; i < count; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = Math.random() * 2.0;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 1.0 + r * Math.cos(phi);
                    w.spawnParticle(Particle.LARGE_SMOKE, x, y, z, 1, 0, 0.2, 0, 0.1, null, true);
                }
            }
            // 45-50t: 500 颗随机黑红 DUST 散射（球壳 r=1.0→6.0）
            if (tick >= 45 && tick <= 50) {
                double dustProgress = (double) (tick - 45) / 5.0;
                double dustR = 1.0 + 5.0 * dustProgress;
                int count = 100; // 每帧 100 粒，5 帧共 500 粒
                for (int i = 0; i < count; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double x = foot.getX() + dustR * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + dustR * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 1.0 + dustR * Math.cos(phi);
                    Color c = blend(BLOOD_RED, BLACK_RED, Math.random());
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(c, 1.2f), true);
                }
            }
            // 50-55t: 中心黑紫能量球（BLAST 实心球，r=1.0→2.5）
            if (tick >= 50 && tick <= 55) {
                double ballProgress = (double) (tick - 50) / 5.0;
                double ballR = 1.0 + 1.5 * ballProgress;
                Color ballColor = blend(DARK_PURPLE, BLACK_RED, ballProgress);
                for (int i = 0; i < 100; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double x = foot.getX() + ballR * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + ballR * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 1.0 + ballR * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(ballColor, 1.4f), true);
                }
            }
            // 音效 4: EXPLOSION（40t）
            if (tick == 40) {
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 6.0f, 0.6f);
            }
        }

        // === 阶段 5: 55-65t 4 层冲击波 ===
        if (tick >= 55 && tick <= 65) {
            // 55-57t: 冲击波 1（白）0→8 格
            if (tick >= 55 && tick <= 57) {
                double p = (double) (tick - 55) / 2.0;
                Color[] cs = new Color[] { org.bukkit.Color.WHITE };
                renderShockwave(foot, 1, 8.0, p, cs);
            }
            // 58-60t: 冲击波 2（红）0→12 格
            if (tick >= 58 && tick <= 60) {
                double p = (double) (tick - 58) / 2.0;
                Color[] cs = new Color[] { BLOOD_RED };
                renderShockwave(foot, 1, 12.0, p, cs);
            }
            // 60-62t: 冲击波 3（青延迟）0→16 格
            if (tick >= 60 && tick <= 62) {
                double p = (double) (tick - 60) / 2.0;
                Color cyan = Color.fromRGB(0, 200, 200);
                Color[] cs = new Color[] { cyan };
                renderShockwave(foot, 1, 16.0, p, cs);
            }
            // 62-65t: 冲击波 4（黑红收尾）8→20 格
            if (tick >= 62 && tick <= 65) {
                double p = (double) (tick - 62) / 3.0;
                Color[] cs = new Color[] { BLACK_RED };
                renderShockwave(foot, 1, 20.0, p, cs);
            }
            // 音效 5: EXPLOSION（55t）
            if (tick == 55) {
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 4.0f, 0.6f);
            }
        }

        // === 阶段 6: 65-70t 收尾 ===
        if (tick >= 65 && tick <= 70) {
            // 65-67t: ENTITY_GENERIC_EXPLODE × 2 (1.0f, 0.5f)
            if (tick == 65) {
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0f, 0.5f);
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0f, 0.5f);
            }
            // 裂纹淡出
            if (tick <= 67) {
                double visibility = 0.4 * (1.0 - (tick - 65) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 30, 12.0, visibility, BLACK_RED, 0.9f);
                }
            }
            // 67-70t: WITHER_DEATH + 钟声
            if (tick == 67) {
                w.playSound(foot, Sound.ENTITY_WITHER_DEATH, SoundCategory.HOSTILE, 1.0f, 1.0f);
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
            } else if (tick == 70) {
                w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location center = target.getLocation().add(0, 1.0, 0);
        // v3.3 修复 P1: 与其他 spell onFinish 风格一致, 直接用 head.getWorld()
        World w = center.getWorld();
        // 死亡爆裂
        w.spawnParticle(Particle.LARGE_SMOKE, center, 30, 0.4, 0.4, 0.4, 0.1, null, true);
        for (int i = 0; i < 16; i++) {
            double theta = 2.0 * Math.PI * i / 16;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.DAMAGE_INDICATOR, x, center.getY(), z, 1, 0, 0, 0, 0, null, true);
        }
        w.spawnParticle(Particle.EXPLOSION, center, 1, 0, 0, 0, 0, null, true);
        // v3.2 独有粒子 #1: SOUL 灵魂粒子上升 (凋灵意象, 8/8 spell 独有)
        for (int i = 0; i < 10; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = Math.random() * 0.8;
            w.spawnParticle(Particle.SOUL,
                center.getX() + r * Math.cos(angle), center.getY() - 0.2, center.getZ() + r * Math.sin(angle),
                1, 0, 0.15 + Math.random() * 0.1, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: SCRAPE 撕裂 (凋灵刀刃感, 8/8 spell 独有)
        for (int i = 0; i < 6; i++) {
            double angle = 2 * Math.PI * i / 6;
            w.spawnParticle(Particle.SCRAPE,
                center.getX() + 2.0 * Math.cos(angle), center.getY(), center.getZ() + 2.0 * Math.sin(angle),
                1, 0, 0.1, 0, 0, null, true);
        }
    }

    // ========== 工具方法 ==========

    /**
     * PrismShow drawPrism 完整版：6 顶点 + 3 顶边 + 3 底边 + 3 竖棱 + 24 中环 + 18 顶环
     * 几何来自 PrismShow v7.1，参数化为 Kill 主题色。
     */
    private void drawPrismFull(Location center, double rotation, double height, double radius, Color color, float size) {
        World w = center.getWorld();
        // 1. 6 顶点（3 上 + 3 下）
        for (int i = 0; i < 3; i++) {
            double theta = 2.0 * Math.PI * i / 3 + rotation;
            double x = center.getX() + radius * Math.cos(theta);
            double z = center.getZ() + radius * Math.sin(theta);
            // 上顶点
            w.spawnParticle(Particle.DUST, x, center.getY() + height, z, 1, 0, 0, 0, 0,
                new Particle.DustOptions(color, size * 1.2f), true);
            // 下顶点
            w.spawnParticle(Particle.DUST, x, center.getY(), z, 1, 0, 0, 0, 0,
                new Particle.DustOptions(color, size), true);
        }
        // 2. 3 顶边
        for (int i = 0; i < 3; i++) {
            double t1 = 2.0 * Math.PI * i / 3 + rotation;
            double t2 = 2.0 * Math.PI * ((i + 1) % 3) / 3 + rotation;
            var p1 = new Location(w, center.getX() + radius * Math.cos(t1), center.getY() + height, center.getZ() + radius * Math.sin(t1));
            var p2 = new Location(w, center.getX() + radius * Math.cos(t2), center.getY() + height, center.getZ() + radius * Math.sin(t2));
            drawLine(p1, p2, 12, color, size);
        }
        // 3. 3 底边
        for (int i = 0; i < 3; i++) {
            double t1 = 2.0 * Math.PI * i / 3 + rotation;
            double t2 = 2.0 * Math.PI * ((i + 1) % 3) / 3 + rotation;
            var p1 = new Location(w, center.getX() + radius * Math.cos(t1), center.getY(), center.getZ() + radius * Math.sin(t1));
            var p2 = new Location(w, center.getX() + radius * Math.cos(t2), center.getY(), center.getZ() + radius * Math.sin(t2));
            drawLine(p1, p2, 12, color, size);
        }
        // 4. 3 竖棱
        for (int i = 0; i < 3; i++) {
            double theta = 2.0 * Math.PI * i / 3 + rotation;
            double x = center.getX() + radius * Math.cos(theta);
            double z = center.getZ() + radius * Math.sin(theta);
            var p1 = new Location(w, x, center.getY(), z);
            var p2 = new Location(w, x, center.getY() + height, z);
            drawLine(p1, p2, 12, color, size);
        }
        // 5. 24 中环
        drawCircle(center.clone().add(0, height / 2, 0), radius * 0.8, 24, color, size * 0.7f, rotation);
        // 6. 18 顶环
        drawCircle(center.clone().add(0, height, 0), radius * 0.3, 18, color, size * 0.5f, rotation);
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
