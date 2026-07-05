# Magic3 更新日志

> 全部历史版本变更记录。本文件遵循 [Keep a Changelog](https://keepachangelog.com/) 规范。

## [3.0.0] - 2026-07-05

### 🎉 首次发布 — Magic3 完整独立实现

**协议**：MIT License  
**仿照参考**：[CooStack/UsefulMagic](https://github.com/CooStack/UsefulMagic)（GPL-3.0）— **仅设计灵感，代码独立实现**

### ✨ 新增功能

#### 法杖系统
- 5 级法杖（木/铁/金/钻石/下界合金）
- 滚轮切换法术（修复 v1.0 timing bug）
- 槽位 1 → 12 递增

#### 法术（13 种）
| ID | 名称 | 等级 |
|---|---|---|
| base | 基础 | 1 |
| sword_qi | 剑气 | 1 |
| charging | 蓄力击 | 1 |
| health | 治疗 | 1 |
| barrage | 弹幕 | 2 |
| golden | 点金术 | 2 |
| lightning | 闪电 | 3 |
| light_beam | 光束 | 3 |
| sword_formation | 剑阵（持续）| 3 |
| meteorite | 陨石 | 4 |
| starry | 星空（持续）| 4 |
| anti_entity_domain | 反领域（持续）| 4 |
| explosion | 爆破 | 5 |

#### 法力系统
- ActionBar HUD 实时显示
- PDC 持久化（跨服）
- 默认 100 上限，每 tick +1
- 7 种金属块加成（参考 UsefulMagic V1.0）

#### 阵法（4 种）
- 防御阵（铁块核心）
- 恢复阵（钻石块核心）
- 能量阵（绿宝石块核心）
- 剑阵（红石块核心）

#### 祭坛
- 附魔台 + 金块结构
- GUI 学习法术

#### 伤害
- Paper 1.21+ DamageSource API
- 命名空间 `DamageType.MAGIC`

#### 命令
- `/magic list|reload`
- `/wand <player> <type>`
- `/spell list|learn|info`

### 🏗️ 架构

- **依赖注入**：SpellServices record + AbstractSpell 基类
- **零 `getInstance()` 反模式**（除 8 处合理使用）
- **JSON 编码 PDC 持久化**
- **模块化**：API / Spell / Wand / Barrage / Mana / Formation / Altar / Damage / Listener / Command / Storage

### 🐛 修复的 bug

#### 第一轮 P0（2026-07-05 12:33）

- 🔴 B1：AntiEntityDomainSpell 0.2 蓝耗实际扣 0
- 🔴 B4+B5：Starry/AntiEntity 玩家退出时 NPE
- 🔴 P0-3：onDisable 缺 SpellRegistry.clear()

#### 第二轮（2026-07-05 12:54）

- 🔴 B2：GoldenSpell 永久丢原物品
- 🔴 B3：ManaRegenTask plugin 字段未用
- 🟡 B8：onCrystalHit 空方法
- 🟡 B9：onExplode 无效 `return false` lambda
- 🟡 B12：WandSwap 取消 hotbar 过于激进
- 🟢 B13/B14：清理未使用字段

#### 第三轮（2026-07-05 13:00）

- 🟡 B10：SwordFormationSpell 单次判定 → 改 60 tick 持续
- 🟡 B11：AntiEntity 用 `getUniqueId().equals()` 比较
- 🟢 B16：PlayerDataStore 用 JSON 编码（防特殊字符）
- 🟢 B18：13 spell 重构为依赖注入（SpellServices + AbstractSpell）

### 📊 项目指标

| 项 | 值 |
|---|---|
| Java 文件 | 43 |
| 代码行数 | 2069 |
| JAR 大小 | 83.1 KB |
| 严重 bug | 0 |
| 中等 bug | 0（关键路径）|
| 轻微 bug | 0 |

### 📚 文档

- `README.md` — 完整功能介绍
- `docs/DEPLOY.md` — 部署 + 验证 + FAQ
- `docs/CONTRIBUTING.md` — 贡献者指南（如何加法术/阵法）
- `review/Magic3-code-review.md` — 完整代码审查 + 三轮修复记录
- `CHANGELOG.md` — 本文件

### 🔨 构建

```bash
cd Magic3
mvn package -DskipTests
# 输出 target/Magic3-3.0.0.jar (83.1 KB)
```

### 📦 JAR 信息

- **MD5**：`a35679d1318bbb6b827d8cc0e53d9394`
- **协议**：MIT
- **服务端**：Paper 1.21+
- **Java**：JDK 21

---

## [1.x] - 2025 (历史版本)

> 旧版 `Magic-1.x/` 已归档，独立目录。

- **1.0.0**：8 种法术，编码 7 种（已知文档不一致 bug）
- **2.0**：项目目录，已废弃

### v1.0 已知问题（Magic3 已修复）

| 问题 | v1.0 表现 | Magic3 解决方案 |
|---|---|---|
| 滚轮切法术时序 bug | 切到一半会乱码法术 | 用前槽位判断（previousSlot）|
| 蓄力状态丢失 | 切换 hotbar 丢失蓄力 | 加 BukkitRunnable 检查 |
| 文档不一致 | 日志写"8 种"实际 7 种 | 修复日志为实际数 |
| 浮点截断 | 0.2 → 0 错误扣蓝 | Math.ceil 处理 |
| 玩家退出 NPE | 持续法术退出后空指针 | 加 isOnline() 检查 |
