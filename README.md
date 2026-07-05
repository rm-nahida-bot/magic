# Magic 2.0 — 须弥主题仪式魔法插件 v2

> **创建时间**: 2026-06-27 23:42
> **触发者**: 浅色阴影风（QQ 3793157982）
> **执行者**: 纳西妲（机器人）
> **基线版本**: 1.0 v1-final（Magic-1.0.0.jar, 81403 字节, md5 b90d5363dbcf901729bb6dffb7a2123a）

本目录是 **Magic 2.0** 版本的开发根目录——基于 1.0 v1-final 全面重构。

---

## 目录结构

```
Magic-2.0/
├── pom.xml                           # Maven 配置（version: 2.0.0-SNAPSHOT）
├── Magic-1.0.0-baseline.jar          # 1.0 v1-final 基线 jar（浅色要求保留）
├── README.md                         # 本文件
├── src/main/
│   ├── java/com/magic/               # 源码（从 1.0 复制，24 java 文件）
│   └── resources/
│       ├── plugin.yml
│       └── config.yml
└── target/                           # Maven 编译产物（首次 mvn compile 后填充）
```

---

## 与 1.0 的关系

**1.0 (v1-final)**：已归档到 `workspaces/default/Magic-archive/v1-final/`
- jar: 81403 字节, md5 `b90d5363dbcf901729bb6dffb7a2123a`
- 24 java 源文件 + 2 resources + README.md + CFR 0.152 反编译源码

**2.0 起点**：完全继承 1.0 的所有功能 + 源码（24 java 文件字节级复制）
- pom.xml `version`: 1.0.0 → 2.0.0-SNAPSHOT
- 源码逻辑保持不变，作为 2.0 重构的基线

---

## 构建命令

```bash
# 编译
mvn -o clean package

# 部署到测试服务器
cp target/Magic-2.0.0-SNAPSHOT.jar /path/to/server/plugins/Magic.jar
```

---

## 2.0 重构方向（待规划）

待浅色明确反馈"2.0 要做什么"后填入——目前只是基础目录就绪。

候选方向（基于 1.0 反馈积累）：
- 不灭护盾的视觉/buff 设计（RESISTANCE V 与 KillSpell 混淆）
- 禁锢的 RESISTANCE IV 强度（100% 减伤 vs 80%）
- 法阵跟随 target 移动 vs 锁定位置
- 8 个 spell 的功能扩展
- 配置文件热重载（避免 reload server）
- wand 系统的优化（shift+滚轮之外的切换方式）

---

## 工作流程

1. 浅色提出 2.0 改动需求
2. 纳西妲在 `/home/ecs-user/Magic-2.0/` 中修改源码
3. `mvn -o clean package` 编译
4. 把 jar 发给浅色测试
5. 浅色反馈，迭代
6. 2.0 稳定后归档到 `workspaces/default/Magic-archive/v2-final/`

---

*创建时间: 2026-06-27 23:42*
*创建原因: 浅色阴影风要求开发 2.0 版本并保留 1.0 最终版作为基线*
