package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 禁锢魔法阵 — 8 边铁链 + 6 钩升起 + SOUL_FIRE_FLAME 锁印（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **8 边铁链环**：8 顶点 × 3 节链，每节链 4 颗 DUST（链条外观，区别于其他 spell 的圆环）
 * - **6 钩升起**：6 个 ENTITY_EFFECT 钩从 Y=0 升到 Y=1.2（动画：phase 0→1）
 * - **锁链十字**：中心 4 段向外 DUST 锁链（X 形状向外伸出）
 * - **5 颗 SOUL_FIRE_FLAME 锁印**：头顶 SOUL_FIRE_FLAME 光柱（不是 Heal 的 END_ROD 金光）
 * - **双向螺旋**：地→天暗红 + 天→地 crimson DUST
 * - **收尾**：12 方向 ENTITY_EFFECT 红闪 + SOUL_FIRE_FLAME 锁印
 */
public class BindVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color DEEP_RED   = Color.fromRGB(120, 0, 0);
    private static final Color DARK_RED   = Color.fromRGB(80, 0, 0);
    private static final Color CRIMSON    = Color.fromRGB(180, 30, 30);
    private static final Color DARK_GOLD  = Color.fromRGB(150, 100, 30);

    public BindVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 26);
        this.target = target;
    }

    @Override
    protected void onStart() {
        // 开屏闪光：头顶 ENCHANT 25 颗 + DAMAGE_INDICATOR 4 颗
        Location head = target.getLocation().add(0, 1.0, 0);
        target.getWorld().spawnParticle(Particle.ENCHANT, head, 25, 0.4, 0.4, 0.4, 1.0, null, true);
        target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, head, 4, 0.6, 0.6, 0.6, 0, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double rotSpeed = 0.18;
        double angle = tick * rotSpeed;
        double pulseVal = pulse(tick, 12.0);

        // L1 8 边铁链环（核心记忆点）—— 8 顶点 × 3 节链 × 4 颗粒子/节
        // 链条沿 8 边多边形外缘，每条边画 3 节链（每节 4 颗粒子）
        int chainVerts = 8;
        double chainR = 1.8;
        int linksPerEdge = 3;
        int particlesPerLink = 4;
        // 8 个顶点位置
        double[] chainX = new double[chainVerts];
        double[] chainZ = new double[chainVerts];
        for (int i = 0; i < chainVerts; i++) {
            double theta = 2.0 * Math.PI * i / chainVerts + angle * 0.3; // 链整体缓慢旋转
            chainX[i] = chainR * Math.cos(theta);
            chainZ[i] = chainR * Math.sin(theta);
            // 顶点连接节点
            w.spawnParticle(Particle.DUST,
                foot.getX() + chainX[i], foot.getY(), foot.getZ() + chainZ[i], 1, 0, 0, 0, 0,
                new Particle.DustOptions(DARK_GOLD, 1.0f), true);
        }
        // 每条边画 linksPerEdge 节链
        for (int i = 0; i < chainVerts; i++) {
            int j = (i + 1) % chainVerts;
            double dx = (chainX[j] - chainX[i]) / linksPerEdge;
            double dz = (chainZ[j] - chainZ[i]) / linksPerEdge;
            for (int l = 0; l < linksPerEdge; l++) {
                double baseX = foot.getX() + chainX[i] + dx * l;
                double baseZ = foot.getZ() + chainZ[i] + dz * l;
                // 一节链 = 4 颗 DUST（沿链方向 2 颗 + 垂直方向 2 颗）
                for (int p = 0; p < particlesPerLink; p++) {
                    double offset = (p - 1.5) * 0.08;
                    // 沿链方向（向边中点凸出一点）
                    double nx = (chainX[j] - chainX[i]) / linksPerEdge * 0.5;
                    double nz = (chainZ[j] - chainZ[i]) / linksPerEdge * 0.5;
                    w.spawnParticle(Particle.DUST,
                        baseX + nx + offset * (-nz), foot.getY(), baseZ + nz + offset * nx, 1, 0, 0, 0, 0,
                        new Particle.DustOptions(DEEP_RED, 0.7f), true);
                }
            }
        }

        // L2 6 钩升起（核心记忆点）—— 6 个 ENTITY_EFFECT 钩从 Y=0 升到 Y=1.2
        // 钩的高度 = phase * 1.2（整个 phase 累积）
        int hooks = 6;
        for (int i = 0; i < hooks; i++) {
            double theta = 2.0 * Math.PI * i / hooks;
            double hookR = 1.4;
            double hookX = foot.getX() + hookR * Math.cos(theta);
            double hookZ = foot.getZ() + hookR * Math.sin(theta);
            double hookY = foot.getY() + phase * 1.2;
            Color hookColor = blend(CRIMSON, DARK_RED, pulseVal);
            // 钩中心
            w.spawnParticle(Particle.ENTITY_EFFECT, hookX, hookY, hookZ, 1, 0, 0, 0, 0, hookColor, true);
            // 钩尖（向内弯钩，3 颗 DUST 围钩中心）
            for (int k = 0; k < 3; k++) {
                double ka = 2.0 * Math.PI * k / 3;
                double kx = hookX + 0.15 * Math.cos(ka);
                double kz = hookZ + 0.15 * Math.sin(ka);
                w.spawnParticle(Particle.DUST, kx, hookY + 0.1, kz, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(DARK_GOLD, 0.7f), true);
            }
        }

        // L3 锁链十字（核心记忆点）—— 中心 4 段向外 DUST（X 形状向外伸出）
        if (tick % 2 == 0) {
            int arms = 4;
            for (int i = 0; i < arms; i++) {
                double armTheta = Math.PI / 4 + Math.PI / 2 * i;
                double armEnd_x = foot.getX() + 0.7 * Math.cos(armTheta);
                double armEnd_z = foot.getZ() + 0.7 * Math.sin(armTheta);
                var armStart = foot.clone();
                var armEnd = new Location(w, armEnd_x, foot.getY(), armEnd_z);
                drawLine(armStart, armEnd, 6, DARK_RED, 1.0f);
            }
        }

        // L4 头顶 SOUL_FIRE_FLAME 光柱（5 颗从头顶升到 y+2.5，区别于 Heal 的 END_ROD）
        Location head = target.getLocation();
        for (int i = 0; i < 5; i++) {
            double y = head.getY() + 0.5 + i * 0.4;
            w.spawnParticle(Particle.SOUL_FIRE_FLAME, head.getX(), y, head.getZ(), 1, 0, 0, 0, 0, null, true);
        }

        // L5 双向螺旋（地→天暗红 + 天→地 crimson）
        int spiralSteps = 16;
        for (int i = 0; i < spiralSteps; i++) {
            double frac = (double) i / spiralSteps;
            double y = foot.getY() + frac * 2.2;
            double ang1 = angle + frac * Math.PI * 3;
            double ang2 = -angle + frac * Math.PI * 3;
            double x1 = foot.getX() + 0.5 * Math.cos(ang1);
            double z1 = foot.getZ() + 0.5 * Math.sin(ang1);
            double x2 = foot.getX() + 0.5 * Math.cos(ang2);
            double z2 = foot.getZ() + 0.5 * Math.sin(ang2);
            w.spawnParticle(Particle.DUST, x1, y, z1, 1, 0, 0, 0, 0,
                new Particle.DustOptions(DEEP_RED, 0.7f), true);
            w.spawnParticle(Particle.DUST, x2, y, z2, 1, 0, 0, 0, 0,
                new Particle.DustOptions(CRIMSON, 0.7f), true);
        }
    }

    @Override
    protected void onFinish() {
        // 收尾：12 方向 ENTITY_EFFECT 红闪 + DAMAGE_INDICATOR + 中心 SOUL_FIRE_FLAME 锁印
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        for (int i = 0; i < 12; i++) {
            double theta = 2.0 * Math.PI * i / 12;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.ENTITY_EFFECT, x, center.getY(), z, 1, 0, 0, 0, 0,
                CRIMSON, true);
        }
        w.spawnParticle(Particle.DAMAGE_INDICATOR, center, 8, 0.5, 0.5, 0.5, 0, null, true);
        // 中心 SOUL_FIRE_FLAME 锁印（区别于 Heal 的 HEART）
        w.spawnParticle(Particle.SOUL_FIRE_FLAME, center.getX(), center.getY(), center.getZ(),
            5, 0, 0, 0, 0, null, true);
    }
}