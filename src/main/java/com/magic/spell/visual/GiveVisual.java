package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 给予魔法阵 — 礼物盒（方形）+ 浮现→打开→涌出→盖上动画（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **礼物盒是方形不是圆**：用 drawPolygon(8 边近似方)，区别于所有其他 spell 的圆环
 * - **4 立柱 + 顶盖**：礼物盒结构感
 * - **4 角蝴蝶结**：每角 4 颗粒子（橙+金交替）
 * - **顶盖十字带**：2 条 DUST 橙黄（"礼物带"）
 * - **动画时序**：
 *   - 0-10t：盒从地面浮现（Y 从 0 升到 2.0）
 *   - 10-15t：盒打开（顶盖上移 1.0 + 4 立柱消失）
 *   - 15-22t：粒子涌出（24 颗粒子从顶盖向外散落）
 *   - 22-26t：盖回（顶盖下移 + 立柱重现）
 * - **收尾**：HEART + 12 方向 ENTITY_EFFECT + FIREWORK 彩纸
 */
public class GiveVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color ORANGE = Color.fromRGB(255, 140, 40);
    private static final Color GOLD = Color.fromRGB(255, 200, 60);
    private static final Color WARM_YELLOW = Color.fromRGB(255, 230, 120);
    private static final Color DEEP_RED = Color.fromRGB(180, 60, 20);

    public GiveVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 26);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：HAPPY_VILLAGER（与 Heal 相同但配色是橙金而非金绿，靠整体感受区分）
        target.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, head, 20, 0.4, 0.4, 0.4, 0.5, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.12;
        double pulseVal = pulse(tick, 6.0);

        // 动画时序控制
        // 0-10t：盒从地面浮现（Y 从 0 升到 2.0），boxY = phase_0_0.385 * 2.0
        // 10-15t：盒打开（顶盖上移 1.0 + 4 立柱消失）
        // 15-22t：粒子涌出
        // 22-26t：盖回
        double boxY; // 盒底部 Y（从 0 升到 2.0）
        double lidExtraY; // 顶盖在 boxY 之上额外多高
        boolean pillarsVisible;

        if (phase < 10.0 / 26) {
            // 0-10t：盒浮现
            boxY = phase * 26 * 2.0 / 10.0; // phase 0..0.385 -> 0..2.0
            lidExtraY = 1.5; // 盒高 1.5
            pillarsVisible = true;
        } else if (phase < 15.0 / 26) {
            // 10-15t：盒打开
            double openFrac = (phase * 26 - 10) / 5.0; // 0..1
            boxY = 2.0;
            lidExtraY = 1.5 + openFrac * 1.0; // 1.5..2.5
            pillarsVisible = openFrac < 0.5; // 前半段立柱还在，后半段消失
        } else if (phase < 22.0 / 26) {
            // 15-22t：盖开着，涌出粒子
            boxY = 2.0;
            lidExtraY = 2.5;
            pillarsVisible = false;
        } else {
            // 22-26t：盖回
            double closeFrac = (phase * 26 - 22) / 4.0; // 0..1
            boxY = 2.0;
            lidExtraY = 2.5 - closeFrac * 1.0; // 2.5..1.5
            pillarsVisible = closeFrac > 0.5; // 后半段立柱重现
        }

        // 盒中心 Y
        Location boxBase = new Location(w, foot.getX(), foot.getY() + boxY, foot.getZ());
        Location boxTop = new Location(w, foot.getX(), foot.getY() + boxY + lidExtraY, foot.getZ());

        // L1 礼物盒底面（8 边方形，区别于其他 spell 的圆）
        drawPolygon(boxBase, 1.4, 8, ORANGE, 1.0f);

        // L2 礼物盒顶盖（8 边方形）
        drawPolygon(boxTop, 1.4, 8, GOLD, 1.1f);

        // L3 4 立柱（开合时控制可见性）
        if (pillarsVisible) {
            for (int i = 0; i < 4; i++) {
                double theta = Math.PI / 4 + Math.PI / 2 * i;
                double x = 1.4 * Math.cos(theta);
                double z = 1.4 * Math.sin(theta);
                Location from = new Location(w, boxBase.getX() + x, boxBase.getY(), boxBase.getZ() + z);
                Location to = new Location(w, boxBase.getX() + x, boxTop.getY(), boxBase.getZ() + z);
                drawLine(from, to, 8, GOLD, 0.9f);
            }
        }

        // L4 4 角蝴蝶结（每角 4 颗粒子，橙+金交替）
        if (tick % 2 == 0) {
            for (int i = 0; i < 4; i++) {
                double theta = Math.PI / 4 + Math.PI / 2 * i + angle;
                double x = foot.getX() + 1.7 * Math.cos(theta);
                double z = foot.getZ() + 1.7 * Math.sin(theta);
                for (int j = 0; j < 4; j++) {
                    double jx = 0.15 * Math.cos(j * Math.PI / 2);
                    double jz = 0.15 * Math.sin(j * Math.PI / 2);
                    Color c = j % 2 == 0 ? ORANGE : GOLD;
                    w.spawnParticle(Particle.DUST,
                        x + jx, boxTop.getY() + 0.1, z + jz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(c, 0.9f), true);
                }
            }
        }

        // L5 顶盖十字带（"礼物带"）
        if (pillarsVisible) {
            drawLine(boxTop.clone().add(-1.4, 0.05, 0), boxTop.clone().add(1.4, 0.05, 0), 10, ORANGE, 0.9f);
            drawLine(boxTop.clone().add(0, 0.05, -1.4), boxTop.clone().add(0, 0.05, 1.4), 10, ORANGE, 0.9f);
        }

        // L6 涌出粒子（盒打开阶段：15-22t）
        if (phase >= 15.0 / 26 && phase < 22.0 / 26) {
            if (tick % 2 == 0) {
                int dropCount = 24;
                for (int i = 0; i < dropCount; i++) {
                    double frac = ((tick + i) % 8) / 8.0;
                    double ang = angle + 2.0 * Math.PI * i / dropCount;
                    double radius = 0.3 + frac * 1.8;
                    double x = foot.getX() + radius * Math.cos(ang);
                    double z = foot.getX() == 0 ? 0 : foot.getZ() + radius * Math.sin(ang);
                    double y = boxTop.getY() + 0.5 - frac * 0.6;
                    Color c = blend(ORANGE, WARM_YELLOW, frac);
                    w.spawnParticle(Particle.ENTITY_EFFECT, x, y, z, 1, 0, 0, 0, 0, c, true);
                }
            }
        }

        // L7 暖光穹顶（精简版 120 粒，每 4 tick）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.0 + 0.2 * Math.sin(tick * 0.2 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.0;
                Color c = blend(DEEP_RED, WARM_YELLOW, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        // 礼物送达爆裂：HEART + 12 方向 ENTITY_EFFECT + FIREWORK 彩纸
        Location center = target.getLocation().add(0, 1.5, 0);
        World w = target.getWorld();
        // HEART（区别于 Kill 的黑雾爆裂）
        for (int i = 0; i < 8; i++) {
            w.spawnParticle(Particle.HEART, center, 1, 0.3, 0.3, 0.3, 0.5, null, true);
        }
        // 12 方向 ENTITY_EFFECT 金光
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.ENTITY_EFFECT, x, center.getY(), z, 1, 0, 0, 0, 0, GOLD, true);
        }
        // FIREWORK 彩纸（独特收尾）
        w.spawnParticle(Particle.FIREWORK, center, 30, 0.5, 0.5, 0.5, 0.2, null, true);
    }
}