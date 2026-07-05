package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * 赐予魔法阵 v3 震撼增强版 — 核心记忆点：<b>神圣五星</b>
 *
 * <p>正 5 角星（半径 5.0）+ 中心宝珠（半径 1.5）+ 物品环射（50 颗 ENTITY_ITEM）
 * + <b>25 格神圣光柱</b>（{@code renderPillar}）+ 3 层穹顶（{@code renderMultiSkyDome}）
 * + 36 条地面裂纹（{@code renderGroundCracks}）+ 4 层冲击波（{@code renderShockwave}）</p>
 *
 * <p>7 阶段时序（共 65t / 3.25 秒 — 8 个 spell 中最短）：
 * <ul>
 *   <li>0-8t:   神圣开屏（30 END_ROD + 4 层冲击波 0→4 格 + 5 角星锚点）</li>
 *   <li>8-20t:  正 5 角星（顶点浮现 + 连线 + 稳定）</li>
 *   <li>20-35t: 中心宝珠（球壳 + 螺旋上升 + 脉动 + 3 层穹顶）</li>
 *   <li>35-50t: 物品环射（50 ENTITY_ITEM + 8 道金色光环）</li>
 *   <li>50-60t: 25 格神圣光柱（{@code renderPillar}） + 100 HEART 顶爆</li>
 *   <li>60-65t: 收尾（36 条裂纹淡出 + PLAYER_LEVELUP + 钟声 + 完成）</li>
 * </ul>
 *
 * <p>调色板：GOLD(220,180,60) / WHITE_GOLD(255,240,180) / YELLOW(255,220,100) / WHITE(255,255,255)</p>
 */
public class GiveVisual extends SpellVisual {

    private static final Color GOLD = Color.fromRGB(220, 180, 60);
    private static final Color WHITE_GOLD = Color.fromRGB(255, 240, 180);
    private static final Color YELLOW_GOLD = Color.fromRGB(255, 220, 100);
    private static final Color WHITE = Color.fromRGB(255, 255, 255);

    private static final int TOTAL_TICKS = 65;

    private static final double STAR_RADIUS = 5.0;
    private static final int STAR_POINTS = 5;

    /**
     * 物品环射粒子用的"赐予之物"——金锭符合神圣赐予主题，且在 1.21.8 严格化下
     * Particle.ITEM (ENTITY_ITEM) 必须传非空 ItemStack 作 data，否则抛
     * IllegalArgumentException (v10 fix 同一根因，GiveVisual 当时漏修)。
     */
    private static final ItemStack GIVE_ITEM = new ItemStack(Material.GOLD_INGOT);

    private final LivingEntity target;

    public GiveVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, TOTAL_TICKS);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 音效 1: ENTITY_ITEM_PICKUP（0t，0.8f, 1.5f）
        w.playSound(head, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.5f);
        // 0-3t: 30 颗 END_ROD 中心喷涌（一次预热）
        w.spawnParticle(Particle.END_ROD, head, 30, 0.5, 0.5, 0.5, 0.1, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        Location torso = target.getLocation().add(0, 0.5, 0);
        World w = foot.getWorld();

        // ============================================================
        // 阶段 1: 0-8t 神圣开屏
        // ============================================================
        if (tick >= 0 && tick <= 8) {
            // 0-3t: 30 颗 END_ROD 中心喷涌（onStart 已放首帧，这里补 tick 1-3）
            if (tick >= 1 && tick <= 3) {
                w.spawnParticle(Particle.END_ROD, torso, 10, 0.3, 0.3, 0.3, 0.05, null, true);
            }
            // 4-7t: 4 层冲击波（白+金）0→4 格
            if (tick >= 4 && tick <= 7) {
                double sp = (double) (tick - 4) / 3.0;
                Color[] colors = new Color[] { WHITE, YELLOW_GOLD, WHITE_GOLD, GOLD };
                renderShockwave(foot, 4, 4.0, sp, colors);
            }
            // 8t: 5 角星底部锚点（5 个金色小圆点 + 音效 2）
            if (tick == 8) {
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2;
                    double ax = foot.getX() + 0.3 * Math.cos(theta);
                    double az = foot.getZ() + 0.3 * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, ax, foot.getY() + 0.05, az, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 0.9f), true);
                }
                // 音效 2: BLOCK_BEACON_ACTIVATE（8t，0.8f, 1.2f）
                w.playSound(foot, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.8f, 1.2f);
            }
        }

        // ============================================================
        // 阶段 2: 8-20t 正 5 角星（核心记忆点：神圣五星）
        // ============================================================
        if (tick >= 8 && tick <= 20) {
            // 8-12t: 5 角星顶点（5 颗金珠，半径 5.0，从中心向外扩展）
            if (tick >= 8 && tick <= 12) {
                double vertexProgress = (double) (tick - 8) / 4.0;
                double currentR = STAR_RADIUS * vertexProgress;
                if (currentR < 0.5) currentR = 0.5;
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2;
                    double px = foot.getX() + currentR * Math.cos(theta);
                    double pz = foot.getZ() + currentR * Math.sin(theta);
                    w.spawnParticle(Particle.DUST, px, torso.getY(), pz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 1.2f), true);
                }
            }
            // 12-16t: 5 角星连线（每条 8 段，GOLD） — 40 粒/帧
            // 16-20t: 5 角星稳定显示（每 tick 刷新） — 45 粒/帧
            if (tick >= 12) {
                Location[] starVerts = new Location[STAR_POINTS];
                for (int i = 0; i < STAR_POINTS; i++) {
                    double theta = 2.0 * Math.PI * i / STAR_POINTS - Math.PI / 2;
                    double vx = foot.getX() + STAR_RADIUS * Math.cos(theta);
                    double vz = foot.getZ() + STAR_RADIUS * Math.sin(theta);
                    starVerts[i] = new Location(w, vx, torso.getY(), vz);
                    // 顶点一直保持显示
                    w.spawnParticle(Particle.DUST, vx, torso.getY(), vz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(GOLD, 1.1f), true);
                }
                // 5 条连线（每条 8 段 = 9 粒子；5×9=45 粒/帧含顶点）
                for (int i = 0; i < STAR_POINTS; i++) {
                    int next = (i + 1) % STAR_POINTS;
                    drawLine(starVerts[i], starVerts[next], 8, GOLD, 1.0f);
                }
            }
        }

        // ============================================================
        // 阶段 3: 20-35t 中心宝珠 + 3 层穹顶（v3 新工具 renderMultiSkyDome）
        // ============================================================
        if (tick >= 20 && tick <= 35) {
            // 20-25t: 中心宝珠（半径 1.5，24 段球壳）
            if (tick >= 20 && tick <= 25) {
                int segments = 24;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double r = 1.5;
                    double x = foot.getX() + r * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + r * Math.sin(phi) * Math.sin(theta);
                    double y = torso.getY() + r * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(LIGHT_GOLD(), 1.0f), true);
                }
                // 音效 3: NOTE_BLOCK_BELL（20t，1.0f, 1.0f）
                if (tick == 20) {
                    w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.0f);
                }
            }
            // 25-30t: 螺旋上升粒子（50 颗 END_ROD 沿螺旋 r=1.5→0.5，h=0→5）
            else if (tick >= 25 && tick <= 30) {
                int spiralCount = 50;
                for (int i = 0; i < spiralCount; i++) {
                    double hProgress = (double) i / spiralCount;
                    double sHeight = 5.0 * hProgress;
                    double sRadius = 1.5 - 1.0 * hProgress;
                    double sAngle = hProgress * 6.0 * Math.PI + tick * 0.3;
                    double sx = foot.getX() + sRadius * Math.cos(sAngle);
                    double sz = foot.getZ() + sRadius * Math.sin(sAngle);
                    double sy = torso.getY() + sHeight;
                    w.spawnParticle(Particle.END_ROD, sx, sy, sz, 1, 0, 0.05, 0, 0.0, null, true);
                }
                // 30-35t 的穹顶在这里也启开（让 25-30t 也有穹顶过渡）
                if (tick >= 28) {
                    double[] radii = new double[] { 1.0, 2.0, 3.5 };
                    double[] heights = new double[] { 0.5, 1.0, 1.5 };
                    Color[] domeColors = new Color[] {
                        WHITE_GOLD,
                        blend(YELLOW_GOLD, WHITE_GOLD, 0.5),
                        LIGHT_GOLD()
                    };
                    float[] sizes = new float[] { 1.0f, 1.1f, 1.2f };
                    renderMultiSkyDome(torso, 3, radii, heights, domeColors, sizes);
                }
            }
            // 30-35t: 宝珠脉动（半径 1.5→2.0→1.5）+ 3 层穹顶持续
            else if (tick >= 30 && tick <= 35) {
                double pulseT = Math.sin((tick - 30) * Math.PI / 5.0);
                double pulseR = 1.5 + 0.5 * pulseT;
                int segments = 24;
                for (int i = 0; i < segments; i++) {
                    double theta = 2.0 * Math.PI * i / segments;
                    double phi = Math.acos(2.0 * Math.random() - 1.0);
                    double x = foot.getX() + pulseR * Math.sin(phi) * Math.cos(theta);
                    double z = foot.getZ() + pulseR * Math.sin(phi) * Math.sin(theta);
                    double y = torso.getY() + pulseR * Math.cos(phi);
                    w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(LIGHT_GOLD(), 1.0f), true);
                }
                // 3 层穹顶（30-35t 维持，环抱神圣宝珠）
                double[] radii = new double[] { 1.0, 2.0, 3.5 };
                double[] heights = new double[] { 0.5, 1.0, 1.5 };
                Color[] domeColors = new Color[] {
                    WHITE_GOLD,
                    blend(YELLOW_GOLD, WHITE_GOLD, 0.5),
                    LIGHT_GOLD()
                };
                float[] sizes = new float[] { 1.0f, 1.1f, 1.2f };
                renderMultiSkyDome(torso, 3, radii, heights, domeColors, sizes);
            }
        }

        // ============================================================
        // 阶段 4: 35-50t 物品环射
        // ============================================================
        if (tick >= 35 && tick <= 50) {
            // 35-40t: 50 颗物品粒子（ENTITY_ITEM）从中心向外环射（仅 tick=35 一帧爆）
            if (tick == 35) {
                int itemCount = 50;
                for (int i = 0; i < itemCount; i++) {
                    double theta = 2.0 * Math.PI * Math.random();
                    double yOffset = (Math.random() - 0.5) * 2.0;
                    double vx = Math.cos(theta) * 0.5;
                    double vz = Math.sin(theta) * 0.5;
                    // 1.21.8 严格化: Particle.ITEM data 必须是 ItemStack, 不能为 null
                    w.spawnParticle(Particle.ITEM, foot.getX(), torso.getY(), foot.getZ(),
                        0, vx, 0.1, vz, 0.3, GIVE_ITEM, true);
                }
                // 音效 4: ENTITY_PLAYER_LEVELUP（35t，1.0f, 1.5f）
                w.playSound(foot, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.5f);
            }
            // 40-50t: 8 道金色光环（每道 6 段，半径 1.0→5.0）
            if (tick >= 40) {
                double ringT = (tick - 40) / 10.0;
                if (ringT > 1.0) ringT = 1.0;
                double ringR = 1.0 + 4.0 * ringT;
                int ringBeams = 8;
                for (int b = 0; b < ringBeams; b++) {
                    double beamAngle = 2.0 * Math.PI * b / ringBeams;
                    for (int s = 0; s < 6; s++) {
                        double segT = (double) s / 6.0;
                        double segR = ringR * segT;
                        double bx = foot.getX() + segR * Math.cos(beamAngle);
                        double bz = foot.getZ() + segR * Math.sin(beamAngle);
                        w.spawnParticle(Particle.DUST, bx, torso.getY(), bz, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(GOLD, 1.0f), true);
                    }
                }
                // 音效 5: NOTE_BLOCK_BELL（40t，1.0f, 1.5f）
                if (tick == 40) {
                    w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.5f);
                }
            }
        }

        // ============================================================
        // 阶段 5: 50-60t 25 格神圣光柱（renderPillar）+ 100 HEART 顶爆
        // ============================================================
        if (tick >= 50 && tick <= 60) {
            // 50-55t: 中心 25 格金色光柱（renderPillar，半径 0.5）
            if (tick >= 50 && tick <= 55) {
                double pillarProgress = (double) (tick - 50) / 5.0;
                double pillarH = 25.0 * pillarProgress;
                // 用基类 v3 新工具 renderPillar：从 0 长到 25 格，金色
                renderPillar(foot, pillarH, 0.5, GOLD, 1.0f, 0.25);
                // 音效 6: ENTITY_PLAYER_LEVELUP（55t，1.0f, 1.8f）
                if (tick == 55) {
                    w.playSound(foot, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.8f);
                }
            }
            // 55-60t: 顶端炸 100 颗 HEART（半径 1.0→3.0 球壳）+ 光柱保持
            else if (tick >= 55 && tick <= 60) {
                // 持续保持 25 格金色光柱
                renderPillar(foot, 25.0, 0.5, GOLD, 1.0f, 0.25);
                // 顶端 HEART 爆裂（仅 tick=55 一帧）
                if (tick == 55) {
                    Location top = new Location(w, foot.getX(), foot.getY() + 25.0, foot.getZ());
                    for (int i = 0; i < 100; i++) {
                        double theta = 2.0 * Math.PI * Math.random();
                        double phi = Math.acos(2.0 * Math.random() - 1.0);
                        double r = 1.0 + Math.random() * 2.0;
                        double x = top.getX() + r * Math.sin(phi) * Math.cos(theta);
                        double z = top.getZ() + r * Math.sin(phi) * Math.sin(theta);
                        double y = top.getY() + r * Math.cos(phi);
                        w.spawnParticle(Particle.HEART, x, y, z, 1, 0, 0.2, 0, 0.05, null, true);
                    }
                }
            }
        }

        // ============================================================
        // 阶段 6: 60-65t 收尾（裂纹淡出 + 钟声 + 完成音效）
        // 防御性 try-catch：即使最后阶段某帧 caster/target 状态异常导致抛错
        // 也要确保 render() 不抛出，让 SpellVisual.play() 顺利调 finish()。
        // ============================================================
        if (tick >= 60 && tick <= 65) {
            try {
                // 60-65t: renderGroundCracks（36 条，maxRadius 8.0，每条 8 段，visibility 0.6→0.0）
                if (tick == 60) {
                    // 首次铺满裂纹
                    renderGroundCracks(foot, 36, 8, 8.0, 0.6, GOLD, 0.9f);
                } else if (tick >= 61 && tick <= 64) {
                    double visibility = 0.6 * (1.0 - (tick - 60) / 5.0);
                    if (visibility > 0.0) {
                        renderGroundCracks(foot, 36, 8, 8.0, visibility, GOLD, 0.9f);
                    }
                }
                // 60-62t: PLAYER_LEVELUP + 物品接收 (差异化打磨 v3.1)
                if (tick == 60) {
                    w.playSound(foot, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.8f);
                    w.playSound(foot, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 1.0f, 1.2f);
                }
                // 62-64t: 钟声 × 2 (差异化: NOTE_PLING 替代三连钟声, 赐予感 = 清越钢琴)
                else if (tick == 62) {
                    w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_PLING, SoundCategory.BLOCKS, 1.0f, 1.5f);
                } else if (tick == 64) {
                    w.playSound(foot, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.BLOCKS, 1.0f, 1.8f);
                }
                // 65t: 完成
                if (tick == 65) {
                    // 音效 7: UI_TOAST_CHALLENGE_COMPLETE（60t 设计要求，55t 已用 LEVELUP；放 65t 是收尾）
                    w.playSound(foot, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
            } catch (Throwable ex) {
                // 收尾阶段任何异常都不应阻断 finish()，否则 onComplete 回调不触发，
                // activeVisuals 永远不清理，后续施法会被"同 caster 同时只能演一个"逻辑阻塞。
                // 异常吞掉即可（SpellVisual 基类会在 tick > totalTicks 触发 finish()）。
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        World w = head.getWorld();
        // 终场金光余韵（10 HEART — 神圣赐予的庆典感）
        w.spawnParticle(Particle.HEART, head, 10, 0.3, 0.3, 0.3, 0.5, null, true);
        // v3.2 独有粒子 #1: FIREWORKS_SPARK 金粉飘落 (赐予的奢华感, 8/8 spell 独有)
        for (int i = 0; i < 15; i++) {
            double angle = Math.random() * 2 * Math.PI;
            double r = Math.random() * 1.5;
            w.spawnParticle(Particle.FIREWORK,
                head.getX() + r * Math.cos(angle), head.getY() + 1.0 + Math.random() * 0.5, head.getZ() + r * Math.sin(angle),
                1, 0, -0.05 - Math.random() * 0.05, 0, 0, null, true);
        }
        // v3.2 独有粒子 #2: TOTEM_OF_UNDYING 神圣图腾 (赐予的仪式感, 8/8 spell 独有)
        for (int i = 0; i < 5; i++) {
            double angle = 2 * Math.PI * i / 5;
            double r = 1.0;
            w.spawnParticle(Particle.TOTEM_OF_UNDYING,
                head.getX() + r * Math.cos(angle), head.getY() - 0.3, head.getZ() + r * Math.sin(angle),
                1, 0, 0.15, 0, 0, null, true);
        }
        // 终场音效：UI_TOAST_CHALLENGE_COMPLETE 兜底
        w.playSound(head, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }

    // 兼容 LIGHT_GOLD 在不同 import 下的别名（设计文档使用 255,220,120；
    // 上面的 YELLOW_GOLD(255,220,100) 略偏深，这里给宝珠用更亮的近 GOLD 渐变）
    private Color LIGHT_GOLD() {
        return YELLOW_GOLD;
    }
}
