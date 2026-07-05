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
 * 禁锢魔法阵 v3 震撼增强版 — 核心记忆点：<b>锁链囚笼</b>
 *
 * <p>12 铁链（5.0 格半径，每道 30 段 + <b>链节粒子</b>） + 8 束缚圈 + 6 束缚纹路
 * + 中心锁扣（粗十字 + 镣铐粒子） + <b>3 层禁锢穹顶</b>（renderMultiSkyDome）
 * + 36 条裂纹 + 4 层冲击波</p>
 *
 * <p>6 阶段时序（共 70t / 3.5 秒）：
 * <ul>
 *   <li>0-10t: 暗黑开屏（30 LARGE_SMOKE + 4 层冲击波 0→4 格 + 12 链底部锚点）</li>
 *   <li>10-25t: 12 锁链延伸（4+4+4 道铁链 + 链节粒子 + 360 粒/帧稳定）</li>
 *   <li>25-40t: 8 束缚圈收紧（r=4.0→1.5，逆向旋 5°/t）+ 6 束缚纹路</li>
 *   <li>40-55t: 中心锁扣（粗十字 + 12 锁链向内收紧 + 4 道红伤粒子）</li>
 *   <li>55-65t: 囚笼成型（36 条裂纹 + <b>3 层禁锢穹顶</b> + 4 层冲击波 0→12 格）</li>
 *   <li>65-70t: 收尾（铁门关 ×2 + 锁链断 + 钟声 + 裂纹淡出）</li>
 * </ul>
 *
 * <p>调色板：DARK_STEEL / STEEL / CHAIN_GOLD / COPPER（铁灰锁链 + 金色链节 + 铜色锁扣）</p>
 */
public class BindVisual extends SpellVisual {

    // 差异化打磨 v3.1: 紫色撞色 → 铁灰色 (铁链本色 + design-doc DARK_GRAY/LIGHT_GRAY)
    private static final Color DARK_STEEL = Color.fromRGB(50, 55, 65);
    private static final Color STEEL = Color.fromRGB(150, 160, 180);
    private static final Color CHAIN_GOLD = Color.fromRGB(220, 180, 60);
    private static final Color COPPER = Color.fromRGB(200, 100, 50);

    private static final int TOTAL_TICKS = 70;

    private static final double CHAIN_RADIUS = 5.0;
    private static final int CHAIN_COUNT = 12;
    private static final int CHAIN_SEGMENTS = 30;

    private final LivingEntity target;

    public BindVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 开屏预热：30 颗 LARGE_SMOKE 中心喷涌（紫黑烟）
        w.spawnParticle(Particle.LARGE_SMOKE, head, 30, 0.5, 0.5, 0.5, 0.05, null, true);
        // 中心紫光一闪
        w.spawnParticle(Particle.DUST, head, 12, 0.3, 0.3, 0.3, 0.0,
            new Particle.DustOptions(STEEL, 1.4f), true);
        // 音效 1: BLOCK_CHAIN_PLACE (0t)
        w.playSound(head, Sound.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 1.0f, 0.5f);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();

        // === 阶段 1: 0-10t 暗黑开屏 ===
        if (tick >= 0 && tick <= 10) {
            // 1-3t: 30 颗 LARGE_SMOKE 中心喷涌补帧（紫黑烟柱）
            if (tick >= 1 && tick <= 3) {
                for (int i = 0; i < 10; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double r = Math.random() * 0.5;
                    double x = foot.getX() + r * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(theta);
                    w.spawnParticle(Particle.LARGE_SMOKE, x, foot.getY() + 0.3 + r, z,
                        1, 0, 0.15, 0, 0.02, null, true);
                }
            }
            // 4-7t: 4 层冲击波（紫→金）0→4 格
            if (tick >= 4 && tick <= 7) {
                double sp = (double) (tick - 4) / 3.0;
                Color[] colors = new Color[] { DARK_STEEL, STEEL, CHAIN_GOLD, COPPER };
                renderShockwave(foot, 4, 4.0, sp, colors);
            }
            // 8-10t: 12 链底部锚点（12 个金色小圆点）
            if (tick >= 8 && tick <= 10) {
                for (int i = 0; i < CHAIN_COUNT; i++) {
                    double theta = 2.0 * Math.PI * i / CHAIN_COUNT;
                    double ax = foot.getX() + 0.3 * Math.cos(theta);
                    double az = foot.getZ() + 0.3 * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(CHAIN_GOLD, 0.9f), true);
                }
            }
        }

        // === 阶段 2: 10-25t 12 锁链延伸（核心记忆点：铁链囚笼开始成型） ===
        if (tick >= 10 && tick <= 25) {
            // 10-21t: 4+4+4 锁链分批延伸
            if (tick <= 21) {
                int batch = (tick - 10) / 4;
                int chainStart = batch * 4;
                double chainProgress = (double) ((tick - 10) % 4 + 1) / 4.0;
                for (int c = chainStart; c < chainStart + 4; c++) {
                    double theta = 2.0 * Math.PI * c / CHAIN_COUNT;
                    double ex = foot.getX() + CHAIN_RADIUS * chainProgress * Math.cos(theta);
                    double ez = foot.getZ() + CHAIN_RADIUS * chainProgress * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.2, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                    // 主链（CHAIN_GOLD）
                    drawLine(root, tip, CHAIN_SEGMENTS, CHAIN_GOLD, 1.0f);
                    // 链节粒子（沿链每隔几段加一个 COPPER 小球，模拟链节）
                    for (int link = 1; link <= 4; link++) {
                        double lt = (double) link / 5.0 * chainProgress;
                        if (lt > chainProgress) break;
                        double lx = foot.getX() + CHAIN_RADIUS * lt * Math.cos(theta);
                        double lz = foot.getZ() + CHAIN_RADIUS * lt * Math.sin(theta);
                        w.spawnParticle(Particle.DUST, lx, foot.getY() + 0.2, lz, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(COPPER, 0.6f), true);
                    }
                }
            }
            // 22-25t: 12 锁链稳定显示（每 tick 刷新，含链节）
            else {
                for (int c = 0; c < CHAIN_COUNT; c++) {
                    double theta = 2.0 * Math.PI * c / CHAIN_COUNT;
                    double ex = foot.getX() + CHAIN_RADIUS * Math.cos(theta);
                    double ez = foot.getZ() + CHAIN_RADIUS * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.2, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                    // 主链
                    drawLine(root, tip, CHAIN_SEGMENTS, CHAIN_GOLD, 1.0f);
                    // 链节（每道 5 个 COPPER 节点，模拟铁链节）
                    for (int link = 1; link <= 5; link++) {
                        double lt = (double) link / 6.0;
                        double lx = foot.getX() + CHAIN_RADIUS * lt * Math.cos(theta);
                        double lz = foot.getZ() + CHAIN_RADIUS * lt * Math.sin(theta);
                        w.spawnParticle(Particle.DUST, lx, foot.getY() + 0.2, lz, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(COPPER, 0.7f), true);
                    }
                    // 链顶镣铐（DRIPPING_OBSIDIAN_TEAR 暗示铁环）
                    w.spawnParticle(Particle.DAMAGE_INDICATOR, ex, foot.getY() + 0.2, ez,
                        1, 0, 0, 0, 0.0, null, true);
                }
            }
            // 音效 2: BLOCK_CHAIN_PLACE (10t) — 12 锁链锁定
            if (tick == 10) {
                w.playSound(foot, Sound.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 1.0f, 0.8f);
            }
        }

        // === 阶段 3: 25-40t 8 束缚圈收紧（r=4.0→1.5，逆向旋 5°/t） ===
        if (tick >= 25 && tick <= 40) {
            double ringsR;
            if (tick <= 30) {
                ringsR = 4.0 - 1.0 * ((tick - 25) / 5.0); // 4.0 → 3.0
            } else if (tick <= 35) {
                ringsR = 3.0 - 1.0 * ((tick - 30) / 5.0); // 3.0 → 2.0
            } else {
                ringsR = 2.0 - 0.5 * ((tick - 35) / 5.0); // 2.0 → 1.5
            }
            // 8 束缚圈（逆向旋 5°/t = -π/36 per tick，STEEL）
            double ringRotation = -tick * Math.PI / 36.0;
            int rings = 8;
            for (int r = 0; r < rings; r++) {
                double phaseOffset = 2.0 * Math.PI * r / rings + ringRotation;
                int ringPoints = 8;
                for (int p = 0; p < ringPoints; p++) {
                    double theta = phaseOffset + 2.0 * Math.PI * p / ringPoints;
                    double px = foot.getX() + ringsR * Math.cos(theta);
                    double pz = foot.getZ() + ringsR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, foot.getY() + 0.1, pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(STEEL, 1.0f), true);
                }
            }
            // 35-40t: 6 束缚纹路（从中心向 6 方向延伸 5.0 格，每道 20 段，DARK_STEEL）
            if (tick >= 35) {
                int lines = 6;
                for (int l = 0; l < lines; l++) {
                    double theta = 2.0 * Math.PI * l / lines;
                    double ex = foot.getX() + 5.0 * Math.cos(theta);
                    double ez = foot.getZ() + 5.0 * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.1, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.1, foot.getZ());
                    drawLine(root, tip, 20, DARK_STEEL, 0.9f);
                }
            }
            // 音效 3: BLOCK_IRON_DOOR_CLOSE (25t) — 束缚圈合拢
            if (tick == 25) {
                w.playSound(foot, Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.6f);
            }
        }

        // === 阶段 4: 40-55t 中心锁扣（粗十字 + 12 锁链向内收紧 + 4 道红伤粒子） ===
        if (tick >= 40 && tick <= 55) {
            // 40-45t: 中心粗十字（半径 0.5，4 道 DAMAGE_INDICATOR，COPPER 锁扣感）
            if (tick <= 45) {
                for (int d = 0; d < 4; d++) {
                    double theta = Math.PI / 2 * d;
                    double ex = foot.getX() + 0.5 * Math.cos(theta);
                    double ez = foot.getZ() + 0.5 * Math.sin(theta);
                    for (int p = 0; p < 2; p++) {
                        w.spawnParticle(Particle.DAMAGE_INDICATOR, ex, foot.getY() + 0.5, ez,
                            1, 0, 0.05, 0, 0.0, null, true);
                    }
                    // COPPER 锁扣粒子
                    w.spawnParticle(Particle.DUST, ex, foot.getY() + 0.5, ez, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(COPPER, 1.2f), true);
                }
            }
            // 45-50t: 12 锁链向内收紧（CHAIN_RADIUS 5.0→3.0）
            if (tick >= 45 && tick <= 50) {
                double shrinkR = 5.0 - 2.0 * ((tick - 45) / 5.0);
                for (int c = 0; c < CHAIN_COUNT; c++) {
                    double theta = 2.0 * Math.PI * c / CHAIN_COUNT;
                    double ex = foot.getX() + shrinkR * Math.cos(theta);
                    double ez = foot.getZ() + shrinkR * Math.sin(theta);
                    Location tip = new Location(w, ex, foot.getY() + 0.2, ez);
                    Location root = new Location(w, foot.getX(), foot.getY() + 0.2, foot.getZ());
                    drawLine(root, tip, CHAIN_SEGMENTS, CHAIN_GOLD, 1.0f);
                    // 收紧的链节
                    for (int link = 1; link <= 4; link++) {
                        double lt = (double) link / 5.0;
                        double lx = foot.getX() + shrinkR * lt * Math.cos(theta);
                        double lz = foot.getZ() + shrinkR * lt * Math.sin(theta);
                        w.spawnParticle(Particle.DUST, lx, foot.getY() + 0.2, lz, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(COPPER, 0.6f), true);
                    }
                }
            }
            // 50-55t: 4 道红伤粒子（半径 0.5→2.0 球壳，DAMAGE_INDICATOR）
            if (tick >= 50 && tick <= 55) {
                double dmgProgress = (double) (tick - 50) / 5.0;
                double dmgR = 0.5 + 1.5 * dmgProgress;
                int dmgCount = 50;
                for (int i = 0; i < dmgCount; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double x = foot.getX() + dmgR * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + dmgR * Math.sin(phi) * Math.sin(theta);
                    double y = foot.getY() + 0.5 + dmgR * Math.cos(phi);
                    w.spawnParticle(Particle.DAMAGE_INDICATOR, x, y, z, 1, 0, 0, 0, 0.0, null, true);
                }
            }
            // 音效 4: ENTITY_ELDER_GUARDIAN_CURSE (40t) — 中心锁扣诅咒
            if (tick == 40) {
                w.playSound(foot, Sound.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 3.0f, 0.5f);
            }
        }

        // === 阶段 5: 55-65t 囚笼成型（裂纹 + 3 层禁锢穹顶 + 4 层冲击波） ===
        if (tick >= 55 && tick <= 65) {
            // 55-60t: renderGroundCracks（36 条，maxRadius 10.0, visibility 0.6, DARK_STEEL）
            if (tick <= 60) {
                if (tick == 55) {
                    renderGroundCracks(foot, 36, 30, 10.0, 0.6, DARK_STEEL, 0.9f);
                }
            }
            // 60-65t: 3 层禁锢穹顶（renderMultiSkyDome — 之前漏掉的核心） + 4 层冲击波
            else {
                // 60-64t: 3 层禁锢穹顶（头顶紫金渐变，3 层不同高度/半径，模拟锁链穹顶笼顶）
                if (tick <= 64) {
                    double[] radii = new double[] { 2.5, 4.0, 5.5 };
                    double[] heights = new double[] { 2.5, 3.0, 3.5 };
                    Color[] colors = new Color[] {
                        COPPER,
                        CHAIN_GOLD,
                        blend(CHAIN_GOLD, STEEL, 0.5)
                    };
                    float[] sizes = new float[] { 1.2f, 1.1f, 1.0f };
                    Location domeCenter = foot.clone().add(0, 0.3, 0);
                    renderMultiSkyDome(domeCenter, 3, radii, heights, colors, sizes);
                }
                // 60-65t: 4 层冲击波（暗灰→红）0→12 格
                double sp = (double) (tick - 60) / 4.0;
                Color[] colors = new Color[] { DARK_STEEL, STEEL, CHAIN_GOLD, COPPER };
                renderShockwave(foot, 4, 12.0, sp, colors);
            }
            // 音效 5: ENTITY_GENERIC_EXPLODE 小 (55t) — 囚笼成型
            if (tick == 55) {
                w.playSound(foot, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0f, 0.5f);
            }
        }

        // === 阶段 6: 65-70t 收尾 ===
        if (tick >= 65 && tick <= 70) {
            // 65-66t: BLOCK_IRON_DOOR_CLOSE × 2
            if (tick == 65) {
                w.playSound(foot, Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.6f);
            } else if (tick == 66) {
                w.playSound(foot, Sound.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.6f);
            }
            // 67t: BLOCK_CHAIN_BREAK + 钟声
            if (tick == 67) {
                w.playSound(foot, Sound.BLOCK_CHAIN_BREAK, SoundCategory.BLOCKS, 1.0f, 0.5f);
                w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
            // 65-67t: 裂纹淡出（DARK_STEEL）
            if (tick <= 67) {
                double visibility = 0.6 * (1.0 - (tick - 65) / 2.0);
                if (visibility > 0.0) {
                    renderGroundCracks(foot, 36, 30, 10.0, visibility, DARK_STEEL, 0.9f);
                }
            }
            // 70t: 完成提示
            if (tick == 70) {
                w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        // v3.3 修复 P1: 与其他 spell onFinish 风格一致, 直接用 head.getWorld()
        World w = head.getWorld();
        // 终场紫色烟雾
        w.spawnParticle(Particle.LARGE_SMOKE, head, 15, 0.3, 0.3, 0.3, 0.05, null, true);
        // 终场 6 颗 COPPER 锁扣粒子（"锁扣合拢" 残余）
        for (int i = 0; i < 6; i++) {
            double theta = 2.0 * Math.PI * i / 6;
            w.spawnParticle(Particle.DUST,
                head.getX() + 0.5 * Math.cos(theta), head.getY(), head.getZ() + 0.5 * Math.sin(theta),
                1, 0, 0, 0, 0, new Particle.DustOptions(COPPER, 1.0f), true);
        }
        // v3.2 独有粒子 #1: WAX_ON 链节点 (锁链锚定感, 8/8 spell 独有)
        for (int i = 0; i < 8; i++) {
            double angle = 2 * Math.PI * i / 8;
            double r = 0.8;
            w.spawnParticle(Particle.WAX_ON,
                head.getX() + r * Math.cos(angle), head.getY() - 0.5, head.getZ() + r * Math.sin(angle),
                1, 0, 0, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: SCRAPE 封印感 (锁链节点打磨)
        for (int i = 0; i < 12; i++) {
            double angle = 2 * Math.PI * i / 12;
            double r = 1.5;
            w.spawnParticle(Particle.SCRAPE,
                head.getX() + r * Math.cos(angle), head.getY() + 0.3, head.getZ() + r * Math.sin(angle),
                1, 0, 0, 0, 0, null, true);
        }
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}
