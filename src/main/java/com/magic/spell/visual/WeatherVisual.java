package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 天气魔法阵 — 6 雪花母题 + 12 暴风柱 + 雪花上升（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **6 雪花母题**：6 个完整雪花（中心 + 4 长臂 + 2 短臂），每雪花 9 颗粒子，逆时针旋转
 * - **12 角暴风柱**：12 顶点 ENTITY_EFFECT 冷白绕身旋转（不是 Heal 的 4 精灵球，是 12 暴风柱）
 * - **倒三角雪霜符号**：3 顶点连线 DEEP_BLUE（区别于 Heal 的医疗十字 + Bind 的锁链十字）
 * - **SNOWFLAKE 上升**：每 tick 6 颗 SNOWFLAKE 从地面升到 y+2.5，绕中心逆时针旋转
 * - **SNOWFLAKE 开屏**（区别于 Heal 的绿色 HAPPY_VILLAGER）
 * - **收尾**：16 颗 SNOWFLAKE 环向爆裂 + 雪雾 CLOUD
 */
public class WeatherVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color ICE_BLUE = Color.fromRGB(150, 220, 255);
    private static final Color DEEP_BLUE = Color.fromRGB(40, 80, 180);
    private static final Color WHITE = Color.fromRGB(240, 250, 255);
    private static final Color FROST = Color.fromRGB(200, 240, 255);

    public WeatherVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 24);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：SNOWFLAKE（区别于 Heal 的绿色 HAPPY_VILLAGER）
        target.getWorld().spawnParticle(Particle.SNOWFLAKE, head, 15, 0.4, 0.4, 0.4, 0.05, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.14;
        double pulseVal = pulse(tick, 10.0);

        // L1 6 雪花母题（核心记忆点）—— 6 个完整雪花逆时针旋转
        // 每个雪花 = 中心白点 + 4 长臂 + 2 短臂 + 6 短尖
        for (int s = 0; s < 6; s++) {
            double theta = 2.0 * Math.PI * s / 6 - angle; // 逆时针
            double x = foot.getX() + 1.6 * Math.cos(theta);
            double z = foot.getZ() + 1.6 * Math.sin(theta);
            Location center = new Location(w, x, foot.getY() + 0.4, z);
            // 中心白点
            w.spawnParticle(Particle.DUST, center, 1, 0, 0, 0, 0,
                new Particle.DustOptions(WHITE, 1.2f), true);
            // 4 长臂（每臂 3 段）
            for (int a = 0; a < 4; a++) {
                double armAngle = Math.PI / 2 * a;
                for (int r = 1; r <= 3; r++) {
                    double rx = 0.15 * r * Math.cos(armAngle);
                    double rz = 0.15 * r * Math.sin(armAngle);
                    w.spawnParticle(Particle.DUST,
                        center.getX() + rx, center.getY(), center.getZ() + rz, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(ICE_BLUE, 0.8f), true);
                    // 短臂（在 r=2 处，每长臂有 2 短臂）
                    if (r == 2) {
                        for (int sub = 0; sub < 2; sub++) {
                            double subAng = armAngle + Math.PI / 4 * (sub == 0 ? 1 : -1);
                            double srx = 0.2 * Math.cos(subAng);
                            double srz = 0.2 * Math.sin(subAng);
                            w.spawnParticle(Particle.DUST,
                                center.getX() + srx, center.getY(), center.getZ() + srz, 1, 0, 0, 0, 0,
                                new Particle.DustOptions(FROST, 0.6f), true);
                        }
                    }
                }
            }
        }

        // L2 12 暴风柱（核心记忆点）—— 12 顶点 ENTITY_EFFECT 冷白绕身旋转
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12 + angle;
            double x = foot.getX() + 2.3 * Math.cos(theta);
            double z = foot.getZ() + 2.3 * Math.sin(theta);
            // 暴风柱每 tick 升 0.05（垂直方向）（区别于 Heal 的精灵球是水平轨道）
            double y = foot.getY() + 0.3 + (tick + i) % 10 * 0.2;
            w.spawnParticle(Particle.ENTITY_EFFECT, x, y, z, 1, 0, 0, 0, 0,
                blend(ICE_BLUE, WHITE, pulseVal), true);
        }

        // L3 倒三角雪霜符号（核心记忆点）—— 3 顶点连线 DEEP_BLUE
        if (tick % 2 == 0) {
            Location v1 = new Location(w, foot.getX(), foot.getY() + 0.05, foot.getZ() - 1.0);
            Location v2 = new Location(w, foot.getX() - 0.866, foot.getY() + 0.05, foot.getZ() + 0.5);
            Location v3 = new Location(w, foot.getX() + 0.866, foot.getY() + 0.05, foot.getZ() + 0.5);
            drawLine(v1, v2, 10, DEEP_BLUE, 1.0f);
            drawLine(v2, v3, 10, DEEP_BLUE, 1.0f);
            drawLine(v3, v1, 10, DEEP_BLUE, 1.0f);
        }

        // L4 雪花上升（核心记忆点）—— 每 tick 6 颗 SNOWFLAKE 从地面升到 y+2.5
        if (tick % 2 == 0) {
            int flakes = 6;
            for (int i = 0; i < flakes; i++) {
                double frac = ((tick + i * 4) % 20) / 20.0;
                double y = foot.getY() + frac * 2.5;
                double theta = angle + frac * Math.PI * 3;
                double x = foot.getX() + 0.6 * Math.cos(theta);
                double z = foot.getZ() + 0.6 * Math.sin(theta);
                w.spawnParticle(Particle.SNOWFLAKE, x, y, z, 1, 0, 0, 0, 0, null, true);
            }
        }

        // L5 冷光穹顶（精简版 120 粒，每 4 tick）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.3 + 0.2 * Math.sin(tick * 0.2 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.0;
                Color c = blend(DEEP_BLUE, WHITE, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        // 寒冷冲击波：16 颗 SNOWFLAKE 环向爆裂 + 雪雾 CLOUD
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        for (int i = 0; i < 16; i++) {
            double theta = 2.0 * Math.PI * i / 16;
            double x = center.getX() + 2.0 * Math.cos(theta);
            double z = center.getZ() + 2.0 * Math.sin(theta);
            w.spawnParticle(Particle.SNOWFLAKE, x, center.getY(), z, 1, 0, 0, 0, 0, null, true);
        }
        w.spawnParticle(Particle.CLOUD, center, 10, 0.5, 0.5, 0.5, 0.05, null, true);
    }
}