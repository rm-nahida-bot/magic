package com.magic.spell.visual;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * 灭杀魔法阵 — 倒五芒 + 死亡 X 裂开 + 骨灰下沉（v14）
 *
 * 视觉记忆点（一眼区分）：
 * - **倒五芒**：五芒顶点朝下（区别于 Heal 的正六瓣花和 Time 的 12 链塔）
 * - **死亡 X 裂开**：X 中心裂开向两端分开（X 距中心距离随 phase 0..1 增大）
 * - **3 圈逆向旋环**：3 个圆环交替方向旋转（区别于 Heal 的同向 4 圈）
 * - **4 颗骨灰下沉**：LARGE_SMOKE 从 Y+0.5 缓慢下沉到 Y-0.5（不是 Heal 的上升）
 * - **黑紫穹顶**：120 粒精简版穹顶（暗红→黑紫渐变）
 *
 * v12：法阵出现在 target 身上（不是 caster 身上）。
 */
public class KillVisual extends SpellVisual {

    private static final Color DARK_RED = Color.fromRGB(100, 10, 10);
    private static final Color BLOOD = Color.fromRGB(180, 0, 0);
    private static final Color BLACK_RED = Color.fromRGB(40, 0, 0);
    private static final Color BLACK_PURPLE = Color.fromRGB(20, 0, 30);
    private static final Color PURE_BLACK = Color.fromRGB(10, 0, 0);

    private final LivingEntity target;

    public KillVisual(Plugin plugin, Player caster, LivingEntity target) {
        super(plugin, caster, 24);
        this.target = target;
    }

    @Override
    protected void onStart() {
        if (!isValidTarget()) return;
        Location head = target.getLocation().add(0, 1.0, 0);
        // 开屏：黑烟 + 红伤指示器（区别于 Heal 的绿色 HAPPY_VILLAGER）
        target.getWorld().spawnParticle(Particle.LARGE_SMOKE, head, 10, 0.3, 0.3, 0.3, 0.05, null, true);
        target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, head, 5, 0.5, 0.5, 0.5, 0, null, true);
    }

    @Override
    protected void render(int tick, double phase) {
        if (!isValidTarget()) return;
        Location foot = target.getLocation().add(0, 0.1, 0);
        World w = foot.getWorld();
        double angle = tick * 0.16;
        double pulseVal = pulse(tick, 14.0);

        // L1 3 圈逆向旋环（核心记忆点）
        // 外圈 24 点中速正向，中圈 16 点反向加速，内圈 12 点慢正向
        drawCircle(foot, 2.4, 24, BLACK_RED, 1.0f, angle);
        drawCircle(foot, 1.6, 16, blend(DARK_RED, BLACK_RED, pulseVal), 0.9f, -angle * 1.4);
        drawCircle(foot, 0.8, 12, BLOOD, 1.0f, angle * 0.5);

        // L2 倒五芒星（5 顶点倒置，逆向旋转）—— 核心记忆点
        if (tick % 2 == 0) {
            int star = 5;
            // 倒置：起始角度偏移 π/star（让顶点指向下）
            for (int i = 0; i < star; i++) {
                double theta = 2.0 * Math.PI * i / star + Math.PI / star - angle;
                double x = foot.getX() + 1.5 * Math.cos(theta);
                double z = foot.getZ() + 1.5 * Math.sin(theta);
                // 顶点 DAMAGE_INDICATOR 红伤标记
                w.spawnParticle(Particle.DAMAGE_INDICATOR, x, foot.getY(), z, 1, 0, 0, 0, 0, null, true);
                // 顶点 DUST 红高光
                w.spawnParticle(Particle.DUST, x, foot.getY() + 0.1, z, 1, 0, 0, 0, 0,
                    new Particle.DustOptions(BLOOD, 1.0f), true);
            }
        }

        // L3 死亡 X 裂开（核心记忆点）—— X 距中心距离随 phase 增大（0→0.5）
        double xSplit = 0.5 + 1.0 * phase; // X 端点距中心 0.5..1.5
        // X 臂 1：从 (-x, -x) 到 (x, x)
        Location c1a = new Location(w, foot.getX() - xSplit, foot.getY(), foot.getZ() - xSplit);
        Location c1b = new Location(w, foot.getX() + xSplit, foot.getY(), foot.getZ() + xSplit);
        drawLine(c1a, c1b, 12, DARK_RED, 1.1f);
        // X 臂 2：从 (-x, +x) 到 (+x, -x)
        Location c2a = new Location(w, foot.getX() - xSplit, foot.getY(), foot.getZ() + xSplit);
        Location c2b = new Location(w, foot.getX() + xSplit, foot.getY(), foot.getZ() - xSplit);
        drawLine(c2a, c2b, 12, DARK_RED, 1.1f);

        // L4 4 颗骨灰下沉（核心记忆点）—— LARGE_SMOKE 从 Y+0.5 缓慢下沉到 Y-0.5
        // 用 tick 控制下沉进度：起始 Y = 0.5 - tick * 0.04，到 Y-0.5 后重新开始
        double smokeY = 0.5 - (tick % 20) * 0.04; // Y 在 0.5..-0.26 之间循环
        for (int i = 0; i < 4; i++) {
            double theta = Math.PI / 4 + Math.PI / 2 * i;
            double x = foot.getX() + 1.0 * Math.cos(theta);
            double z = foot.getZ() + 1.0 * Math.sin(theta);
            w.spawnParticle(Particle.LARGE_SMOKE,
                x, foot.getY() + smokeY, z, 1, 0, -0.05, 0, 0.02, null, true);
        }

        // L5 黑紫穹顶（精简版 120 粒，每 4 tick 一次）
        if (tick % 4 == 0) {
            for (int i = 0; i < 120; i++) {
                double theta = 2.0 * Math.PI * i / 120;
                double r = 2.4 + 0.2 * Math.sin(tick * 0.2 + i * 0.05);
                double y = foot.getY() + 0.5 + Math.random() * 3.5;
                Color c = blend(DARK_RED, BLACK_PURPLE, Math.random());
                w.spawnParticle(Particle.DUST,
                    foot.getX() + r * Math.cos(theta), y, foot.getZ() + r * Math.sin(theta),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 1.0f - (float) Math.random() * 0.4f), true);
            }
        }
    }

    @Override
    protected void onFinish() {
        if (!isValidTarget()) return;
        // 死亡爆裂：黑雾 + 16 颗 DAMAGE_INDICATOR 环向爆裂 + 中心 EXPLOSION
        Location center = target.getLocation().add(0, 1.0, 0);
        World w = target.getWorld();
        w.spawnParticle(Particle.LARGE_SMOKE, center, 30, 0.4, 0.4, 0.4, 0.1, null, true);
        for (int i = 0; i < 16; i++) {
            double theta = 2.0 * Math.PI * i / 16;
            double x = center.getX() + 1.5 * Math.cos(theta);
            double z = center.getZ() + 1.5 * Math.sin(theta);
            w.spawnParticle(Particle.DAMAGE_INDICATOR, x, center.getY(), z, 1, 0, 0, 0, 0, null, true);
        }
        // 中心 EXPLOSION 一颗（收尾）
        w.spawnParticle(Particle.EXPLOSION, center, 1, 0, 0, 0, 0, null, true);
    }

    /** target 已死亡 / 不在线 / 不存在时安全跳过 */
    private boolean isValidTarget() {
        return target != null && target.isValid() && !target.isDead();
    }
}