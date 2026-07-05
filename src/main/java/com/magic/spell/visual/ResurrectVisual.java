package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 复活魔法阵 — 36 羽光壳展翅 + 圣十字中心（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **36 羽光壳**：36 条径向 DUST（不是圆环！是径向羽片，从中心向外展开）
 * - **Y 升程**：36 羽从 y+0 升到 y+2.0 展开成翅膀形（不是其他 spell 的平面）
 * - **双层光环**：内 12 顶点白金小环 + 外 24 顶点金色大环
 * - **6 条上升圣光**：6 条金色螺旋上升（相位差 60°）
 * - **TOTEM_OF_UNDYING 开屏**（区别于 Heal 的 HAPPY_VILLAGER）
 * - **收尾**：40 颗 TOTEM_OF_UNDYING + 10 颗垂直 END_ROD 圣光柱
 */
public class ResurrectVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color WHITE_GOLD = Color.fromRGB(255, 245, 200);
    private static final Color PURE_GOLD = Color.fromRGB(255, 200, 80);
    private static final Color DEEP_GOLD = Color.fromRGB(180, 130, 30);
    private static final Color HOLY_WHITE = Color.fromRGB(255, 255, 240);
    private static final Color SOFT_GOLD = Color.fromRGB(255, 220, 130);

    public ResurrectVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 32);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：TOTEM_OF_UNDYING（区别于 Heal 的 HAPPY_VILLAGER）+ END_ROD
        target.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, head, 30, 0.4, 0.4, 0.4, 1.0, null, true);
        target.getWorld().spawnParticle(Particle.END_ROD, head, 15, 0.3, 0.3, 0.3, 0.5, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.10;
        double pulseVal = pulse(tick, 14.0);

        // L1 内层光环 12 顶点白金小环（脉动）
        drawCircle(foot, 1.0, 12, WHITE_GOLD, 1.2f + (float) pulseVal * 0.4f, angle);

        // L2 外层光环 24 顶点金色大环
        drawCircle(foot, 2.0, 24, PURE_GOLD, 1.0f, -angle * 0.7);

        // L3 36 羽光壳展翅（核心记忆点）—— 36 条径向 DUST（径向羽片，不是圆）
        // Y 升程：随 phase 从 y+0 升到 y+2.0
        // X 展程：随 phase 从 r=0.5 展到 r=2.0
        double yLift = phase * 2.0; // 0..2.0
        double wingRadius = 0.5 + 1.5 * phase; // 0.5..2.0
        int feathers = 36;
        for (int i = 0; i < feathers; i++) {
            double theta = 2.0 * Math.PI * i / feathers + angle * 0.5;
            // 羽片起点（中心）
            double fx = foot.getX();
            double fz = foot.getZ();
            // 羽片终点（径向外）
            double tx = foot.getX() + wingRadius * Math.cos(theta);
            double tz = foot.getZ() + wingRadius * Math.sin(theta);
            // 羽片从起点到终点（颜色从白到金渐变）
            double ty = foot.getY() + 0.05 + yLift * (i % 2 == 0 ? 1.0 : 0.85); // 奇偶羽片略错落
            Location fLoc = new Location(w, fx, ty, fz);
            Location tLoc = new Location(w, tx, ty, tz);
            drawLine(fLoc, tLoc, 6, i % 2 == 0 ? WHITE_GOLD : SOFT_GOLD, 0.8f);
        }

        // L4 圣十字中心（核心记忆点）—— 竖长 + 横短十字（金色 DUST）
        // 竖长：y+0..1.6
        drawLine(foot.clone(), foot.clone().add(0, 1.6, 0), 10, PURE_GOLD, 1.3f);
        // 横短：y+1.0 处水平线 4 段
        drawLine(foot.clone().add(-0.5, 1.0, 0), foot.clone().add(0.5, 1.0, 0), 6, PURE_GOLD, 1.3f);

        // L5 6 条金色螺旋上升（相位差 60°）
        int spirals = 6;
        for (int s = 0; s < spirals; s++) {
            double frac = ((tick + s * 5) % 28) / 28.0;
            double y = foot.getY() + frac * 2.8;
            double theta = angle + frac * Math.PI * 3 + s * Math.PI / 3;
            double radius = 0.5 + 0.15 * Math.sin(frac * Math.PI * 2);
            double x = foot.getX() + radius * Math.cos(theta);
            double z = foot.getZ() + radius * Math.sin(theta);
            Color c = blend(SOFT_GOLD, WHITE_GOLD, frac);
            w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                new Particle.DustOptions(c, 0.9f), true);
        }

        // L6 神圣穹顶（精简版 120 粒，每 4 tick）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.4 + 0.2 * Math.sin(tick * 0.2 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.0;
                Color c = blend(DEEP_GOLD, HOLY_WHITE, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        // 神圣降临：40 颗 TOTEM_OF_UNDYING + 10 颗垂直 END_ROD 圣光柱
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 40, 0.5, 0.5, 0.5, 1.0, null, true);
        for (int i = 0; i < 10; i++) {
            w.spawnParticle(Particle.END_ROD,
                center.clone().add(0, i * 0.3, 0), 1, 0, 0, 0, 0, null, true);
        }
        // 12 颗 HEART 圣爱（区别于其他 spell 的收尾）
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.HEART, x, center.getY(), z, 1, 0, 0, 0, 0, null, true);
        }
    }
}