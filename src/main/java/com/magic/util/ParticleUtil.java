package com.magic.util;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.Location;

/**
 * 粒子工具类 - 所有阵法视觉的核心
 * 使用 force @a 强制所有在线玩家看到
 */
public class ParticleUtil {

    /**
     * 在指定位置播放粒子（强制所有人可见）
     */
    public static void spawnForce(World world, Particle particle, Location loc, int count, double offsetX, double offsetY, double offsetZ, double speed) {
        world.spawnParticle(particle, loc, count, offsetX, offsetY, offsetZ, speed, null, true);
    }

    public static void spawnForce(World world, Particle particle, Location loc, int count) {
        world.spawnParticle(particle, loc, count, 0, 0, 0, 0, null, true);
    }

    public static void spawnDust(World world, Location loc, int count, Color color, float size) {
        Particle.DustOptions dust = new Particle.DustOptions(color, size);
        world.spawnParticle(Particle.DUST, loc, count, 0, 0, 0, 0, dust, true);
    }

    /**
     * 画一个 2D 圆周
     */
    public static void drawCircle(World world, Location center, double radius, Particle particle, int points) {
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            Location loc = new Location(world, x, center.getY() + 0.1, z);
            spawnForce(world, particle, loc, 1);
        }
    }

    /**
     * 画一个彩色的圆周
     */
    public static void drawColorCircle(World world, Location center, double radius, Color color, int points) {
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            Location loc = new Location(world, x, center.getY() + 0.1, z);
            spawnDust(world, loc, 1, color, 1.0f);
        }
    }

    /**
     * 画一个五芒星（5 个顶点 + 连接线）
     */
    public static void drawPentagram(World world, Location center, double radius, Color color) {
        // 5 个顶点（标准五芒星）
        double[] xPoints = new double[5];
        double[] zPoints = new double[5];
        for (int i = 0; i < 5; i++) {
            double angle = 2 * Math.PI * i / 5 - Math.PI / 2;
            xPoints[i] = center.getX() + radius * Math.cos(angle);
            zPoints[i] = center.getZ() + radius * Math.sin(angle);
        }
        // 五芒星连线顺序：0-2-4-1-3-0
        int[] order = {0, 2, 4, 1, 3, 0};
        for (int i = 0; i < order.length - 1; i++) {
            int from = order[i], to = order[i + 1];
            drawLine(world, center, xPoints[from], zPoints[from], xPoints[to], zPoints[to], color, 15);
        }
    }

    /**
     * 画一条直线（粒子）
     */
    public static void drawLine(World world, Location center, double x1, double z1, double x2, double z2, Color color, int steps) {
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double x = x1 + (x2 - x1) * t;
            double z = z1 + (z2 - z1) * t;
            Location loc = new Location(world, x, center.getY() + 0.1, z);
            spawnDust(world, loc, 1, color, 1.0f);
        }
    }

    /**
     * 画一个 3D 立方体框架
     */
    public static void drawCube(World world, Location center, double size, Color color) {
        double h = size / 2;
        // 8 个顶点
        double[][] vertices = {
            {center.getX() - h, center.getY() - h, center.getZ() - h},
            {center.getX() + h, center.getY() - h, center.getZ() - h},
            {center.getX() + h, center.getY() - h, center.getZ() + h},
            {center.getX() - h, center.getY() - h, center.getZ() + h},
            {center.getX() - h, center.getY() + h, center.getZ() - h},
            {center.getX() + h, center.getY() + h, center.getZ() - h},
            {center.getX() + h, center.getY() + h, center.getZ() + h},
            {center.getX() - h, center.getY() + h, center.getZ() + h},
        };
        // 12 条棱
        int[][] edges = {
            {0,1},{1,2},{2,3},{3,0},  // 底面
            {4,5},{5,6},{6,7},{7,4},  // 顶面
            {0,4},{1,5},{2,6},{3,7}   // 立柱
        };
        for (int[] edge : edges) {
            double[] a = vertices[edge[0]];
            double[] b = vertices[edge[1]];
            for (int i = 0; i <= 8; i++) {
                double t = i / 8.0;
                Location loc = new Location(world,
                    a[0] + (b[0]-a[0])*t,
                    a[1] + (b[1]-a[1])*t,
                    a[2] + (b[2]-a[2])*t);
                spawnDust(world, loc, 1, color, 1.0f);
            }
        }
    }

    /**
     * 画一个旋转的 3D 立方体框架
     * yaw/pitch 用于把顶点绕 Y/X 轴旋转后再画线段
     * force @a 让所有人可见
     */
    public static void drawRotatedCube(World world, Location center, double size, double yaw, double pitch) {
        double h = size / 2;
        double cosY = Math.cos(yaw), sinY = Math.sin(yaw);
        double cosP = Math.cos(pitch), sinP = Math.sin(pitch);
        double[][] verts = {
            {-h,-h,-h},{h,-h,-h},{h,-h,h},{-h,-h,h},
            {-h,h,-h},{h,h,-h},{h,h,h},{-h,h,h}
        };
        int[][] edges = {{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        for (int[] edge : edges) {
            for (int i = 0; i <= 4; i++) {
                double t = i / 4.0;
                double x = verts[edge[0]][0] + (verts[edge[1]][0] - verts[edge[0]][0]) * t;
                double y = verts[edge[0]][1] + (verts[edge[1]][1] - verts[edge[0]][1]) * t;
                double z = verts[edge[0]][2] + (verts[edge[1]][2] - verts[edge[0]][2]) * t;
                // Yaw 旋转 (XZ 平面)
                double rx = x * cosY - z * sinY;
                double rz = x * sinY + z * cosY;
                // Pitch 旋转 (YR 平面，R 是 XZ 投影)
                double ry = y * cosP - rz * sinP;
                rz = y * sinP + rz * cosP;
                Location loc = new Location(world, center.getX() + rx, center.getY() + ry, center.getZ() + rz);
                spawnForce(world, Particle.END_ROD, loc, 1);
            }
        }
    }
}
