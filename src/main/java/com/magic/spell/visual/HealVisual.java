package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 治疗魔法阵 — 6瓣花 + 4 精灵球 + 医疗十字（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - 6 瓣花（每瓣 3 颗粒子：中心 + 两侧），随 phase 向心收拢（区别于其他 spell 的静态芒）
 * - 4 颗 ENTITY_EFFECT 精灵球绕中心轨道旋转（轨道半径 1.0，phase × 2π 速度）
 * - 中心医疗十字：粗竖线（y=0..1.6）+ 4 短横臂（金色）
 * - 顶部 HAPPY_VILLAGER 开屏（绿色治疗光）
 * - 顶部上涌 END_ROD 光柱
 * - 收尾：HEART + 金色穹顶 120 粒（不是 240 全尺寸）
 */
public class HealVisual extends SpellVisual {


    protected final LivingEntity target;
    private static final Color DEEP_GREEN = Color.fromRGB(40, 120, 50);
    private static final Color LIGHT_GREEN = Color.fromRGB(120, 220, 100);
    private static final Color GOLD = Color.fromRGB(220, 180, 60);
    private static final Color WHITE_GOLD = Color.fromRGB(255, 240, 180);

    public HealVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 22);
        this.target = target;
    }

    @Override
    protected void onStart() {
        Location head = target.getLocation().add(0, 1.0, 0);
        // 绿色治疗光（开屏闪光）
        target.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, head, 20, 0.5, 0.5, 0.5, 1.0, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (caster == null || !caster.isOnline() || target == null || !target.isValid()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);

        // L1 底座：4 圈同心圆（深绿→浅绿→金），交替反向旋
        Color[] ringColors = { DEEP_GREEN, Color.fromRGB(60, 170, 70), LIGHT_GREEN, GOLD };
        double[] ringRadii = { 0.5, 0.9, 1.3, 1.7 };
        int[] ringPoints = { 12, 16, 20, 24 };
        double angle = tick * 0.10;
        for (int r = 0; r < 4; r++) {
            double sign = (r % 2 == 0) ? 1.0 : -1.0;
            drawCircle(foot, ringRadii[r], ringPoints[r], ringColors[r], 0.8f, angle * sign);
        }

        // L2 6 瓣花（每瓣 3 颗粒子）—— 核心视觉记忆点
        // 6 顶点：每顶点画 1 个花瓣（中心 + 两侧），随 phase 向心收拢（缩放 1.0→0.6）
        int petals = 6;
        double petalScale = 1.0 - 0.4 * phase; // 收拢
        double petalAngle = angle * 0.7;
        for (int i = 0; i < petals; i++) {
            double theta = 2.0 * Math.PI * i / petals + petalAngle;
            double px = foot.getX() + 1.2 * petalScale * Math.cos(theta);
            double pz = foot.getZ() + 1.2 * petalScale * Math.sin(theta);
            // 花瓣中心
            target.getWorld().spawnParticle(Particle.DUST, px, foot.getY(), pz, 1, 0, 0, 0, 0,
                new Particle.DustOptions(LIGHT_GREEN, 1.0f), true);
            // 花瓣两侧（垂直于 theta 方向）
            double tx = Math.cos(theta + Math.PI / 2);
            double tz = Math.sin(theta + Math.PI / 2);
            double sideOff = 0.18 * petalScale;
            target.getWorld().spawnParticle(Particle.DUST,
                px + sideOff * tx, foot.getY() + 0.05, pz + sideOff * tz, 1, 0, 0, 0, 0,
                new Particle.DustOptions(LIGHT_GREEN, 0.7f), true);
            target.getWorld().spawnParticle(Particle.DUST,
                px - sideOff * tx, foot.getY() + 0.05, pz - sideOff * tz, 1, 0, 0, 0, 0,
                new Particle.DustOptions(LIGHT_GREEN, 0.7f), true);
        }

        // L3 4 精灵球轨道 —— 核心视觉记忆点
        int sprites = 4;
        for (int i = 0; i < sprites; i++) {
            double orbit = phase * Math.PI * 4 + Math.PI * 2 * i / sprites;
            double orbX = foot.getX() + 1.0 * Math.cos(orbit);
            double orbZ = foot.getZ() + 1.0 * Math.sin(orbit);
            // 精灵球颜色：随 phase 在浅绿→金渐变
            Color orbColor = blend(LIGHT_GREEN, GOLD, phase);
            target.getWorld().spawnParticle(Particle.ENTITY_EFFECT,
                orbX, foot.getY() + 0.3, orbZ, 1, 0, 0, 0, 0, orbColor, true);
        }

        // L4 医疗十字（中心粗竖线 + 4 短横臂）
        double crossSize = 0.5;
        // 中心粗竖线
        var crossBottom = foot.clone();
        var crossTop = foot.clone().add(0, 1.6, 0);
        drawLine(crossBottom, crossTop, 10, GOLD, 1.4f);
        // 4 短横臂
        for (int i = 0; i < 4; i++) {
            double armTheta = Math.PI / 4 + Math.PI / 2 * i;
            double armEnd_x = foot.getX() + crossSize * Math.cos(armTheta);
            double armEnd_z = foot.getZ() + crossSize * Math.sin(armTheta);
            var armStart = foot.clone().add(0, 0.8, 0);
            var armEnd = new Location(target.getWorld(), armEnd_x, 0.8, armEnd_z);
            drawLine(armStart, armEnd, 6, GOLD, 1.2f);
        }

        // L5 上涌光柱（END_ROD 金色）
        double pillarY = foot.getY() + 0.5 + (tick % 6) * 0.4;
        if (pillarY < foot.getY() + 2.5) {
            target.getWorld().spawnParticle(Particle.END_ROD,
                foot.getX(), pillarY, foot.getZ(), 1, 0, 0, 0, 0, null, true);
        }
    }

    @Override
    protected void onFinish() {
        // 收尾：HEART + 金色穹顶 120 粒（精简版，不是 240 全穹顶）
        Location head = target.getLocation().add(0, 1.0, 0);
        target.getWorld().spawnParticle(Particle.HEART, head, 10, 0.3, 0.3, 0.3, 0.5, null, true);

        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        for (int i = 0; i < 120; i++) {
            double theta = 2.0 * Math.PI * Math.random();
            double r = 1.5 + Math.random() * 1.0;
            double y = foot.getY() + 0.5 + Math.random() * 3.0;
            w.spawnParticle(Particle.DUST,
                foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                1, 0, 0, 0, 0, new Particle.DustOptions(blend(GOLD, WHITE_GOLD, Math.random()), 1.2f), true);
        }
    }
}