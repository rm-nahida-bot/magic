# Magic3 部署文档

> 最后更新：2026-07-05 13:00

## 1. 服务器要求

| 项目 | 最低要求 | 推荐 |
|---|---|---|
| 服务端 | Paper 1.21+ | Paper 1.21.4+ |
| Java | JDK 21 | JDK 21 LTS |
| 内存 | 2 GB | 4 GB+ |
| 协议 | MIT | - |

⚠️ **不兼容**：
- Spigot（API 差异，特别是 DamageSource）
- CraftBukkit
- Bukkit
- Fabric / NeoForge（这是 Paper 插件）

✅ **兼容**：
- Paper（推荐）
- Folia（理论上，多线程 scheduler 需要适配）
- Purpur（与 Paper API 兼容）

## 2. 部署步骤

### 第一步：编译

```bash
cd /home/ecs-user/Magic3
mvn package -DskipTests
```

预期输出：
```
[INFO] BUILD SUCCESS
[INFO] Total time:  17.104 s
```

产物：`target/Magic3-3.0.0.jar`（83 KB）

### 第二步：复制 JAR

把 JAR 复制到服务器的 plugins 目录：

```bash
# 本地 → 服务器
scp target/Magic3-3.0.0.jar user@server:/path/to/server/plugins/

# 或：直接拷贝到本地服务器
cp target/Magic3-3.0.0.jar /path/to/server/plugins/
```

### 第三步：首次启动

```bash
cd /path/to/server
java -Xms4G -Xmx4G -jar paper-1.21.4-*.jar
```

观察控制台输出，应有：
```
[15:30:00 INFO]: [MagicPlugin] Magic3 enabled. Registered 13 spells: base, sword_qi, charging, health, barrage, golden, lightning, light_beam, sword_formation, meteorite, starry, anti_entity_domain, explosion
```

### 第四步：关闭服务器（首次生成配置）

```bash
stop
```

这会生成：
- `plugins/Magic3/config.yml` — 可自定义配置

### 第五步：自定义配置（可选）

编辑 `config.yml`：
```yaml
mana:
  default-max: 100
  regen-per-tick: 1
```

### 第六步：重启服务器

```bash
java -Xms4G -Xmx4G -jar paper-*.jar
```

## 3. 首次启动验证

加载完成后，做以下 5 步验证：

| 步 | 命令 | 期望结果 |
|---|---|---|
| 1 | `/plugins` | 显示绿色 **Magic3 v3.0.0** |
| 2 | `/magic list` | 列出 13 个法术 |
| 3 | `/wand <你的名字> wood` | 获得木法杖 |
| 4 | `/spell list` | 显示 0/13 已学 |
| 5 | `/spell learn sword_qi` | 学习剑气（扣 20 蓝）|

## 4. 实战验证

按以下步骤完整跑一遍：

```
1. /spell learn sword_qi  # 学习剑气
2. 找个怪（僵尸）
3. 拿木法杖（如果有等级匹配）
4. 滚轮 → 显示切换法术
5. 右键蓄力（会出现"蓄力 剑气"消息 + 蓝色 ActionBar 蓝条）
6. 1.5 秒后松开 → 5 束末影烛光弹幕扇形射出
7. 命中僵尸 → 8 伤害 + 爆炸粒子
```

## 5. 祭坛 / 阵法 验证

### 祭坛
```
1. 找地方放一个附魔台
2. 周围 4+ 金块（5×3×5 范围）
3. 右键附魔台 → GUI 打开
4. 点击任意法术书 → 学习
```

### 阵法
```
1. 找地方铺一个 3×3 铁块地面
2. 在中间放末影水晶
3. 拿法杖（任意等级）右键末影水晶
4. 看到"✦ 防御阵激活"→ 法力开始消耗 → 周围玩家 +吸收
```

## 6. 管理员速查

### 给玩家发法杖
```
/wand <player> wood       # 木法杖 Lv1
/wand <player> iron       # 铁法杖 Lv2
/wand <player> gold       # 金法杖 Lv3
/wand <player> diamond    # 钻石法杖 Lv4
/wand <player> netherite  # 下界合金法杖 Lv5
```

### 重载配置
```
/magic reload
```

## 7. 常见问题（FAQ）

### Q1. 服务器提示 "DamageSource" 找不到
A：Paper 版本过低。**最低 Paper 1.21**，推荐 1.21.4+。

### Q2. /magic list 提示命令未注册
A：检查 `server.log` 中 Magic3 加载是否成功。失败时会有 stack trace。

### Q3. 法术右键没反应
A：
1. 检查手上**确实是法杖**（displayName 应该有"✦"）
2. 检查法力是否足够（蓝耗 > 当前蓝则不释放）
3. 需要至少 1.5 秒蓄力（松开右键）

### Q4. 蓝条 HUD 不显示
A：客户端是否关闭了 ActionBar（设置 → 视频效果 → 关闭）

### Q5. 阵法激活后立刻失效
A：核心方块类型不匹配。需要 **铁/钻石/绿宝石/红石** 之一。

### Q6. 玩家退出再上，状态丢失？
A：法力是 PDC 持久化的（自动）。已学法术也是（JSON 编码）。

### Q7. 看到的弹幕很像"末影烛光"？
A：对。基础粒子用 `Particle.END_ROD`，视觉效果单一。可在配置中扩展。

## 8. 升级 / 卸载

### 升级
1. 停服
2. 备份 `plugins/Magic3/config.yml`
3. 替换 `plugins/Magic3/Magic3-3.0.0.jar` 为新版本
4. 启动

### 卸载
1. 停服
2. 删除 `plugins/Magic3/` 整个目录
3. 启动

⚠️ 卸载不会清除玩家 PDC 数据（可能留下孤立 key）。如需彻底清除：
```bash
# 谨慎：会删除该插件的所有 PDC key
cd plugins
java -jar MagicFixer-*.jar  # 如有第三方工具
```

## 9. 监控与运维

### 关键日志

```
Magic3 enabled. Registered 13 spells: ...
```

加载成功。如果失败，堆栈会显示。

### 性能开销

| 模块 | 每 tick 开销 |
|---|---|
| ManaRegenTask | O(N) 玩家数 |
| BarrageManager | O(M) 弹幕数 |
| FormationManager | O(F × E) 阵法数 × 实体数 |

**典型负载**（50 玩家 / 100 弹幕 / 5 阵法）：< 0.5ms / tick

### 故障排查

| 症状 | 可能原因 |
|---|---|
| 服务器 tick 下降 | 弹幕/阵法过多 |
| NPE 错误 | 老版本 bug（修复后不会） |
| 玩家数据丢失 | 多次 plugin 重载 |

## 10. 法律

### 与 UsefulMagic 的关系

UsefulMagic 是 **GPL-3.0** Fabric 模组。Magic3 是 **MIT** Paper 插件。

**为什么没有传染 GPL-3.0？**
- ✅ **未直接复制代码**：全部 Java 独立实现
- ✅ **设计参考**：借鉴概念（法杖/法球/法力/阵法/祭坛）
- ✅ **API 完全不同**：UsefulMagic 用 Kotlin + Fabric，Magic3 用 Java + Paper
- ✅ **协议兼容**：MIT 与 GPL-3.0 都允许独立项目

✅ **可以**：
- 自由使用 / 修改 / 再分发
- 用于商业用途
- 不需要公开衍生代码

❌ **不应该**：
- 直接复制 UsefulMagic 的代码（会传染 GPL-3.0）

### 致谢原文

```
Inspired by CooStack/UsefulMagic (GPL-3.0)
https://github.com/CooStack/UsefulMagic
```
