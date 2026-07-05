package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 时间魔法阵 — 12 链时钟塔 + 时针绕转（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **12 链时钟塔**：12 个垂直金色 DUST 链从地面（y+0）升到塔顶（y+2.5）
 * - **12 刻度时钟环**：地面 12 顶点环（金色 DUST）+ 12 紫刻度线
 * - **时针绕转**：6 颗 DAMAGE_INDICATOR 沿径向（中心 → r=1.8）排成时针，随 phase 顺时针转一圈
 * - **紫色 PORTAL 开屏**（区别于 Heal 的绿色 HAPPY_VILLAGER）
 * - **收尾**：12 方向 WHITE_GOLD ENTITY_EFFECT + 紫色 PORTAL 中心
 */
public class TimeVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color PURPLE = Color.fromRGB(120, 40, 180);
    private static final Color DEEP_PURPLE = Color.fromRGB(60, 20, 100);
    private static final Color BLACK_PURPLE = Color.fromRGB(20, 0, 40);
    private static final Color GOLD = Color.fromRGB(220, 180, 60);
    private static final Color WHITE_GOLD = Color.fromRGB(255, 230, 150);

    public TimeVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 30);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：紫色 PORTAL（区别于 Heal 的绿色 HAPPY_VILLAGER）+ ENCHANT
        target.getWorld().spawnParticle(Particle.PORTAL, head, 30, 0.4, 0.4, 0.4, 1.0, null, true);
        target.getWorld().spawnParticle(Particle.ENCHANT, head, 15, 0.3, 0.3, 0.3, 0.5, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.08;
        double pulseVal = pulse(tick, 16.0);

        // L1 12 刻度时钟环（核心记忆点）—— 12 顶点 + 12 紫刻度线
        drawCircle(foot, 2.4, 12, GOLD, 1.0f, angle * 0.5);
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x1 = foot.getX() + 2.0 * Math.cos(theta);
            double z1 = foot.getZ() + 2.0 * Math.sin(theta);
            double x2 = foot.getX() + 2.4 * Math.cos(theta);
            double z2 = foot.getZ() + 2.4 * Math.sin(theta);
            // 紫刻度线起点
            w.spawnParticle(Particle.DUST, x1, foot.getY(), z1, 1, 0, 0, 0, 0,
                new Particle.DustOptions(PURPLE, 0.7f), true);
            // 金刻度线终点（每小时位置加亮）
            boolean isHourMark = (i % 3 == 0);
            w.spawnParticle(Particle.DUST, x2, foot.getY(), z2, 1, 0, 0, 0, 0,
                new Particle.DustOptions(isHourMark ? GOLD : WHITE_GOLD, isHourMark ? 1.2f : 0.9f), true);
        }

        // L2 12 链时钟塔（核心记忆点）—— 12 顶点 → 塔顶 12 条 12 段 DUST 金色链
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12 + angle * 0.3;
            double x = foot.getX() + 1.5 * Math.cos(theta);
            double z = foot.getZ() + 1.5 * Math.sin(theta);
            Location p1 = new Location(w, x, foot.getY(), z);
            Location p2 = new Location(w, x, foot.getY() + 2.5, z);
            Color c = blend(PURPLE, GOLD, pulseVal);
            drawLine(p1, p2, 12, c, 0.9f);
            // 每条链顶点 1 颗亮金
            w.spawnParticle(Particle.DUST, x, foot.getY() + 2.5, z, 1, 0, 0, 0, 0,
                new Particle.DustOptions(GOLD, 1.0f), true);
        }

        // L3 时针绕转（核心记忆点）—— 6 颗 DAMAGE_INDICATOR 沿径向（中心 → r=1.8）
        // 整个时针绕中心转一圈（phase × 2π）
        double hourAngle = phase * Math.PI * 2;
        for (int r = 1; r <= 6; r++) {
            double radius = r * 0.3;
            double hx = foot.getX() + radius * Math.cos(hourAngle);
            double hz = foot.getZ() + radius * Math.sin(hourAngle);
            w.spawnParticle(Particle.DAMAGE_INDICATOR, hx, foot.getY() + 0.2, hz, 1, 0, 0, 0, 0, null, true);
        }

        // L4 紫黑穹顶（精简版 120 粒，每 4 tick）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.2 + 0.2 * Math.sin(tick * 0.15 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.0;
                Color c = blend(DEEP_PURPLE, BLACK_PURPLE, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        // 时钟归位爆裂：12 方向 WHITE_GOLD ENTITY_EFFECT + 紫色 PORTAL 中心
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x = center.getX() + 2.0 * Math.cos(theta);
            double z = center.getZ() + 2.0 * Math.sin(theta);
            w.spawnParticle(Particle.ENTITY_EFFECT, x, center.getY(), z, 1, 0, 0, 0, 0,
                WHITE_GOLD, true);
        }
        // 中心紫色 PORTAL 钟声敲响
        w.spawnParticle(Particle.PORTAL, center, 20, 0.5, 0.5, 0.5, 1.0, null, true);
        // 12 颗 END_ROD 同时亮起（"钟塔敲响"瞬间）
        Location foot = target.getLocation().add(0, 0.1, 0);
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x = foot.getX() + 1.5 * Math.cos(theta);
            double z = foot.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.END_ROD, x, foot.getY() + 2.5, z, 1, 0, 0, 0, 0, null, true);
        }
    }
}