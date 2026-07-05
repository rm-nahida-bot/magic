package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 召唤魔法阵 — 6 角 7 星召唤阵 + 通天紫黑柱 + 紫螺旋下沉（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **6 角外圈**（drawPolygon 6 边，区别于 Heal 的圆环）
 * - **6 角内接反向子圈**（drawPolygon 6 边反向旋转）
 * - **7 星芒内圈**（7 个金 DUST 顶点）
 * - **通天紫黑柱**：从地面 y+0 升到 y+8，颜色由 BLACK_PURPLE 渐变到 GOLD
 * - **6 角内接三角金色连线**（召唤符文）
 * - **紫色螺旋下沉**：每个 y 高度的粒子都向内收（radius 从 0.5 降到 0.1，区别于 Heal 的上升）
 * - **WITCH + PORTAL 开屏**
 * - **收尾**：巨大 PORTAL 粒子云 + 6 颗 TOTEM_OF_UNDYING
 */
public class SummonVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color CYAN_GREEN = Color.fromRGB(60, 220, 180);
    private static final Color DEEP_PURPLE = Color.fromRGB(100, 30, 160);
    private static final Color BLACK_PURPLE = Color.fromRGB(40, 0, 80);
    private static final Color GOLD = Color.fromRGB(220, 180, 60);
    private static final Color PORTAL = Color.fromRGB(140, 80, 200);

    public SummonVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 28);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：PORTAL + WITCH（紫色调，区别于 Heal 的绿色）
        target.getWorld().spawnParticle(Particle.PORTAL, head, 30, 0.4, 0.4, 0.4, 1.0, null, true);
        target.getWorld().spawnParticle(Particle.WITCH, head, 10, 0.5, 0.5, 0.5, 0.05, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.10;
        double pulseVal = pulse(tick, 12.0);

        // L1 6 角外圈（核心记忆点）—— 用 drawPolygon 画 6 边形（不是圆）
        drawPolygon(foot, 2.5, 6, CYAN_GREEN, 1.2f);
        // 6 顶点 END_ROD 高亮
        for (int i = 0; i < 6; i++) {
            double theta = 2.0 * Math.PI * i / 6 + angle;
            double x = foot.getX() + 2.5 * Math.cos(theta);
            double z = foot.getZ() + 2.5 * Math.sin(theta);
            // 每 2 tick 喷一颗 END_ROD（紫色钩）
            if (tick % 2 == 0) {
                w.spawnParticle(Particle.END_ROD, x, foot.getY() + 0.3, z, 1, 0, 0.05, 0, 0, null, true);
            }
        }

        // L2 6 角内接反向子圈（核心记忆点）—— 用 drawPolygon 6 边形反向旋转
        drawPolygon(foot, 1.7, 6, DEEP_PURPLE, 0.9f);

        // L3 7 星芒内圈（核心记忆点）—— 7 个金 DUST 顶点（区别于 Heal 的 6 瓣花）
        for (int i = 0; i < 7; i++) {
            double theta = 2.0 * Math.PI * i / 7 + angle * 0.5;
            double x = foot.getX() + 1.0 * Math.cos(theta);
            double z = foot.getZ() + 1.0 * Math.sin(theta);
            if (tick % 2 == 0) {
                w.spawnParticle(Particle.DUST, x, foot.getY(), z, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(GOLD, 1.0f), true);
            }
        }

        // L4 通天紫黑柱（核心记忆点）—— 从 y+0 到 y+8，颜色渐变 BLACK_PURPLE → GOLD
        // 16 层 DUST，每层颜色不同
        if (tick % 2 == 0) {
            for (int h = 0; h < 16; h++) {
                double frac = h / 15.0;
                double y = foot.getY() + frac * 8.0;
                double swirlAngle = angle + frac * Math.PI * 4;
                double radius = 0.3 + 0.2 * Math.sin(frac * Math.PI * 2);
                double x = foot.getX() + radius * Math.cos(swirlAngle);
                double z = foot.getZ() + radius * Math.sin(swirlAngle);
                Color c = blend(BLACK_PURPLE, GOLD, frac);
                w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(c, 0.8f), true);
            }
        }

        // L5 6 角内接三角金色连线（召唤符文）
        if (tick % 3 == 0) {
            for (int i = 0; i < 6; i++) {
                double theta1 = 2.0 * Math.PI * i / 6 + angle;
                double theta2 = 2.0 * Math.PI * (i + 2) / 6 + angle;
                double x1 = foot.getX() + 2.0 * Math.cos(theta1);
                double z1 = foot.getZ() + 2.0 * Math.sin(theta1);
                double x2 = foot.getX() + 2.0 * Math.cos(theta2);
                double z2 = foot.getZ() + 2.0 * Math.sin(theta2);
                Location p1 = new Location(w, x1, foot.getY() + 0.05, z1);
                Location p2 = new Location(w, x2, foot.getY() + 0.05, z2);
                drawLine(p1, p2, 10, GOLD, 0.9f);
            }
        }

        // L6 紫色螺旋下沉（核心记忆点）—— 16 层 PARTICLE，radius 从 0.5 收到 0.1（向中心收）
        // 与 L4 通天柱形成"上升+下沉"对偶
        if (tick % 2 == 0) {
            for (int h = 0; h < 16; h++) {
                double frac = h / 15.0;
                double y = foot.getY() + 0.2 + frac * 8.0;
                double swirlAngle = -angle + frac * Math.PI * 4; // 反向
                double radius = 0.5 - 0.4 * frac; // 从 0.5 收到 0.1（向内收）
                double x = foot.getX() + radius * Math.cos(swirlAngle);
                double z = foot.getZ() + radius * Math.sin(swirlAngle);
                Color c = blend(PORTAL, DEEP_PURPLE, frac);
                w.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(c, 0.7f), true);
            }
        }

        // L7 紫黑穹顶（精简版 120 粒，每 4 tick）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.6 + 0.2 * Math.sin(tick * 0.2 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.0;
                Color c = blend(BLACK_PURPLE, PORTAL, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        // 召唤门开启：巨大 PORTAL 粒子云 + 6 颗 TOTEM_OF_UNDYING
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        for (int i = 0; i < 40; i++) {
            double theta = 2.0 * Math.PI * i / 40;
            double y = center.getY() + (i / 40.0) * 3.0;
            double radius = 1.0 + 0.5 * Math.sin(i * 0.5);
            double x = center.getX() + radius * Math.cos(theta);
            double z = center.getZ() + radius * Math.sin(theta);
            w.spawnParticle(Particle.PORTAL, x, y, z, 1, 0, 0, 0, 0.5, null, true);
        }
        // 6 颗 TOTEM_OF_UNDYING（召唤完成标志，区别于其他 spell 的开屏）
        for (int i = 0; i < 6; i++) {
            double theta = 2.0 * Math.PI * i / 6;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.TOTEM_OF_UNDYING, x, center.getY(), z, 1, 0, 0.1, 0, 0, null, true);
        }
    }
}