# Magic 2.0 详细法阵设计文档 v3（震撼增强版）

> **设计原则**：对标 PrismShow v8.0 规模（180t / 9s / 16-40 格冲击波/裂纹）
> **版本基线**: Magic 2.0 v1（30-35t / 1.5-1.75s / 0.5-2.4 格）— md5 58694566ba2b8b2f1cf78537f8c8ee31
> **设计者**: 纳西妲
> **创建时间**: 2026-06-29 14:05
> **目标**: 8 个 spell 全部延长到 65-80t (3-4 秒)、尺度×3-5、加 PrismShow 招牌元素（4 层冲击波 / 36 条裂纹 / 多层穹顶 / 高耸光柱）

---

## 📐 统一参数表（基线）

| 参数 | 数值 | 说明 |
|------|------|------|
| 总时长 | 65-80 ticks (3.25-4.0 秒) | Resurrect 最长 80t，Give 最短 65t |
| 主法阵半径 | 5.0-7.0 格 | 对应 5-7 米 |
| 棱镜 height | 5.5-7.0 格 | Time/Kill 用 |
| 中心光柱 | 6-100 格 | Resurrect 100 格最高 |
| 冲击波半径 | 12-16 格 | 4 层（白→红+青延迟） |
| 地面裂纹 | 36 条 × 30-40 格 | PrismShow 同款 |
| 多层穹顶 | 3+ 层 | 开屏/高潮/收尾 |
| 每 tick 粒子数 | 500-1500 粒 | 当前 200-300 |
| 音效数 | 5-7 个/法阵 | 当前 1-2 个 |
| 渲染频率 | 每 tick 1 次 | 1.0x |

### 新增基类工具（SpellVisual 加 4 个方法）

| 方法签名 | 用途 | 用到的 spell |
|---------|------|------------|
| `protected void renderShockwave(Location impact, int layers, double maxRadius, double tickProgress, Color[] colors)` | 4 层冲击波（白→红+青延迟）| 8/8 |
| `protected void renderGroundCracks(Location center, int crackCount, int segments, double maxRadius, double visibility, Color color, float size)` | 36 条裂纹（PrismShow 同款）| 8/8 |
| `protected void renderMultiSkyDome(Location center, int layerCount, double[] radii, double[] heights, Color[] colors, float[] sizes)` | 3+ 层穹顶 | 8/8 |
| `protected void renderPillar(Location center, double height, double radius, Color color, float size, double spinSpeed)` | 高耸光柱（垂直+螺旋）| 7/8（除 Time）|

### Color 调色板基线（每个 spell 用 3-4 色）

| Spell | DEEP | MID | LIGHT | HIGHLIGHT |
|-------|------|-----|-------|-----------|
| Heal | DEEP_GREEN (40,120,50) | LIGHT_GREEN (120,220,100) | GOLD (220,180,60) | WHITE_GOLD (255,240,180) |
| Time | DEEP_PURPLE (60,0,100) | PURPLE (120,40,200) | CHAIN_GOLD (220,180,60) | ORANGE (255,130,50) |
| Kill | DARK_RED (100,10,10) | BLOOD_RED (180,0,0) | BLACK_RED (40,0,0) | DARK_GRAY (40,40,40) |
| Bind | DARK_GRAY (40,40,40) | DARK_RED (100,10,10) | LIGHT_GRAY (180,180,180) | BLOOD (180,0,0) |
| Weather | CYAN (0,200,200) | GOLD (220,180,60) | WHITE (255,255,255) | DEEP_BLUE (20,40,120) |
| Give | WHITE (255,255,255) | GOLD (220,180,60) | LIGHT_GOLD (255,220,120) | — |
| Summon | MAGENTA (220,0,180) | PURPLE (120,40,200) | DEEP_PURPLE (60,0,100) | — |
| Resurrect | DEEP_GOLD (160,120,30) | GOLD (220,180,60) | WHITE_GOLD (255,240,180) | WHITE (255,255,255) |

### 通用音效库（按语义分类）

| 阶段 | 音效 | 强度 |
|------|------|------|
| 开屏 | BLOCK_BEACON_ACTIVATE | 0.8f, 1.2f |
| 锁定 | ENTITY_WARDEN_HEARTBEAT | 4.0f, 0.8f |
| 充能 | BLOCK_BEACON_AMBIENT | 2.5f, 0.4f |
| 爆发 | ENTITY_GENERIC_EXPLODE | 6.0f, 0.6f |
| 撕裂 | ENTITY_LIGHTNING_BOLT_THUNDER | 8.0f, 0.7f |
| 钟声 | BLOCK_NOTE_BLOCK_BELL | 1.0f, 1.0f-2.0f |
| 治愈 | BLOCK_NOTE_BLOCK_CHIME | 1.0f, 1.5f |
| 神秘 | ENTITY_ENDERMAN_TELEPORT | 1.0f, 0.8f |
| 凋灵 | ENTITY_WITHER_SPAWN | 0.6f, 0.5f |
| 凤凰 | ENTITY_PHANTOM_AMBIENT | 1.0f, 1.0f |
| 锁链 | BLOCK_CHAIN_PLACE / BLOCK_CHAIN_BREAK | 1.0f, 0.5f |
| 铁门 | BLOCK_IRON_DOOR_CLOSE | 1.0f, 0.6f |
| 雷暴 | WEATHER_RAIN | 1.0f, 0.8f |
| 门 | BLOCK_PORTAL_AMBIENT / BLOCK_PORTAL_TRIGGER | 1.0f, 0.8f |
| 物品 | ENTITY_ITEM_PICKUP | 0.8f, 1.5f |
| 升级 | ENTITY_PLAYER_LEVELUP | 1.0f, 1.5f-1.8f |
| 完成 | UI_TOAST_CHALLENGE_COMPLETE | 1.0f, 1.0f |
| 诅咒 | ENTITY_ELDER_GUARDIAN_CURSE | 3.0f, 0.5f |
| 凋零死 | ENTITY_WITHER_DEATH | 1.0f, 1.0f |

---

## ❀ 1. Heal（治愈）— 70t / 3.5 秒

### 核心记忆点：**生命之树**
莲花台 + 6 瓣花 + **3 层树冠**（深绿/浅绿/金）+ **生命之根**（6 道金枝从中心向上展开）+ **6 格治愈圣光柱**

### 调色板
- DEEP_GREEN (40,120,50) / LIGHT_GREEN (120,220,100) / GOLD (220,180,60) / WHITE_GOLD (255,240,180)

### 阶段时序

#### 阶段 1: 0-10t — 冲击波开屏
| tick | 内容 | 粒子数 |
|------|------|--------|
| 0t | BLOCK_BEACON_ACTIVATE 音效（0.8f, 1.2f）| — |
| 1-3t | renderShockwave 第 1 层（白，0→6 格）| 64 粒/层 |
| 4-6t | renderShockwave 第 2 层（金，0→8 格）| 80 粒/层 |
| 7-9t | renderShockwave 第 3 层（绿，0→10 格）| 96 粒/层 |

#### 阶段 2: 10-25t — 莲花台浮现
| tick | 内容 | 参数 |
|------|------|------|
| 10-13t | 莲花台第 1 层（深绿，半径 0.5→0.7）| 12 段，size 0.8f |
| 13-16t | 莲花台第 2 层（浅绿，半径 0.9→1.1）| 16 段，size 0.9f |
| 16-20t | 莲花台第 3 层（金，半径 1.3→1.5）| 20 段，size 1.0f |
| 20-25t | 莲花台全开 + 4 颗 HAPPY_VILLAGER 闪光 | 30 粒 |

#### 阶段 3: 25-40t — 6 瓣花绽放
| tick | 内容 | 参数 |
|------|------|------|
| 25-30t | 6 瓣花第一波（每瓣 4 颗粒子）| 24 粒/帧 |
| 30-35t | 6 瓣花第二波（每瓣 6 颗粒子，旋转 60°/t）| 36 粒/帧 |
| 35-40t | 4 精灵球轨道（半径 1.5，4 颗 ENTITY_EFFECT）| 4 粒/帧 |

#### 阶段 4: 40-55t — 生命之树生长
| tick | 内容 | 参数 |
|------|------|------|
| 40-45t | 中心升 6 格绿色光柱（半径 0.4，30 段 GREEN→GOLD）| 30 粒/帧 |
| 45-50t | 6 道金枝从中心向上展开（高度 5.0，每道 20 段）| 120 粒/帧 |
| 50-55t | 30 片叶绿粒子（HAPPY_VILLAGER）从树冠飘落 | 30 粒/帧 |

#### 阶段 5: 55-65t — 治愈绽放
| tick | 内容 | 参数 |
|------|------|------|
| 55-58t | 顶部爆 60 颗 HEART（半径 1.0→3.0 球壳）| 60 粒 |
| 58-62t | 中心白光（BLAST 实心球，0.5→1.5 球壳）| 100 粒 |
| 62-65t | 4 层穹顶（0.5→6.0 渐变）| 100 粒/层 |

#### 阶段 6: 65-70t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 65-67t | renderGroundCracks（36 条，maxRadius 8.0，visibility 0.6→0.0）| — |
| 67-70t | 钟声 × 3（升调 0.8→1.0→1.2） + UI_TOAST_CHALLENGE_COMPLETE | — |

### 音效清单（7 个）
1. BLOCK_BEACON_ACTIVATE (0t, 0.8f, 1.2f) — 开屏
2. BLOCK_NOTE_BLOCK_CHIME (10t, 1.0f, 1.5f) — 莲花台
3. BLOCK_NOTE_BLOCK_BELL (25t, 1.0f, 1.0f) — 6 瓣花
4. ENTITY_PLAYER_LEVELUP (40t, 1.0f, 1.5f) — 生命之树
5. BLOCK_NOTE_BLOCK_BELL (55t, 1.0f, 1.2f) — 治愈绽放
6. BLOCK_NOTE_BLOCK_BELL (65t, 1.0f, 1.5f) — 收尾钟声 1
7. BLOCK_NOTE_BLOCK_BELL (67t, 1.0f, 1.8f) — 收尾钟声 2
8. UI_TOAST_CHALLENGE_COMPLETE (70t, 1.0f, 1.0f) — 完成

### 阶段粒子数峰值
- 阶段 4（生命之树）: **150 粒/帧** ← 峰值
- 阶段 5（治愈绽放）: **260 粒/帧** ← 总粒子峰值（含 4 层穹顶 100×4）

### 几何参数
- 莲花台: 0.5/0.9/1.3（深/浅/金）
- 6 瓣花: petalRadius 0.6, petalLength 0.4
- 生命之树: 6 道金枝 height 5.0, segments 20
- 圣光柱: height 6.0, radius 0.4
- 4 层穹顶: radius 0.5/1.5/3.0/6.0, particleCount 50/80/120/200

---

## ⌛ 2. Time（时流）— 75t / 3.75 秒

### 核心记忆点：**巨塔时钟**
12 链时钟塔升级版（**5.0 格半径，每道 30 段**）+ 时针 + **三棱镜**（height 6.0/radius 3.0）+ **3 层时间涟漪**

### 调色板
- DEEP_PURPLE (60,0,100) / PURPLE (120,40,200) / CHAIN_GOLD (220,180,60) / ORANGE (255,130,50) / SOFT_CYAN (150,220,255)

### 阶段时序

#### 阶段 1: 0-12t — 紫金冲击波
| tick | 内容 | 参数 |
|------|------|------|
| 0t | BLOCK_BEACON_ACTIVATE (0.8f, 1.2f) | — |
| 1-3t | 冲击波第 1 层（白）0→8 格 | 64 粒 |
| 4-6t | 冲击波第 2 层（金）0→10 格 | 80 粒 |
| 7-9t | 冲击波第 3 层（紫）0→12 格 | 96 粒 |
| 10-12t | 12 链底部锚点浮现（12 个深紫小圆点）| 12 粒 |

#### 阶段 2: 12-28t — 12 链时钟塔升起
| tick | 内容 | 参数 |
|------|------|------|
| 12-15t | 12 链第 1 批（4 道金链向外延伸）| 4 × 30 = 120 粒 |
| 16-19t | 12 链第 2 批（4 道金链，每 tick 旋转 5°）| 120 粒 |
| 20-23t | 12 链第 3 批（4 道金链）| 120 粒 |
| 24-28t | 12 链稳定显示（每 tick 刷新）| 360 粒/帧 |

**链参数**: CHAIN_RADIUS=5.0, CHAIN_COUNT=12, CHAIN_SEGMENTS=30, 每链从中心到 (5.0, 0, 0) 偏转 30°

#### 阶段 3: 28-50t — 时针扫过 + 三棱镜
| tick | 内容 | 参数 |
|------|------|------|
| 28-30t | 12 刻度盘（半径 5.0，CHAIN_GOLD）| 12 粒 |
| 30-50t | 时针每 tick 转 30°（ORANGE 链）| 30 粒/帧 |
| 35-50t | 中心三棱镜（height 6.0, radius 3.0, 旋转 0.15/t）| 200 粒/帧 |
| 40-50t | 中心青色细环（半径 0.5）| 16 粒/帧 |

**三棱镜参数**: drawPrism(rotation=t*0.15, height=6.0, radius=3.0, PURPLE, 1.5f) — 5 部分（3 顶点 + 3 顶边 + 3 立柱 + 24 中环）

#### 阶段 4: 50-65t — 时间涟漪
| tick | 内容 | 参数 |
|------|------|------|
| 50-55t | 涟漪 1（半径 2.0→4.0 收缩，紫）| 48 粒 |
| 55-60t | 涟漪 2（半径 4.0→6.0 收缩，金）| 64 粒 |
| 60-65t | 涟漪 3（半径 6.0→8.0 收缩，橙）+ 36 条裂纹淡入 | 80 粒 + 252 粒 |

#### 阶段 5: 65-72t — 时空撕裂
| tick | 内容 | 参数 |
|------|------|------|
| 65-68t | 中心三棱镜暴升 7 格（紫光）| 200 粒/帧 |
| 68-72t | 顶部爆 200 粒紫金粒子 + 30 颗 PORTAL 粒子 | 230 粒 |

#### 阶段 6: 72-75t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 72-74t | renderGroundCracks visibility 0.4→0.0 | — |
| 74-75t | BLOCK_BEACON_DEACTIVATE (1.0f, 0.8f) + BLOCK_NOTE_BLOCK_BELL | — |

### 音效清单（7 个）
1. BLOCK_BEACON_ACTIVATE (0t, 0.8f, 1.2f) — 开屏
2. ENTITY_WARDEN_HEARTBEAT (12t, 4.0f, 0.8f) — 12 链升起
3. BLOCK_NOTE_BLOCK_BELL (20t, 1.0f, 1.5f) — 链稳定
4. BLOCK_BEACON_AMBIENT (28t, 2.5f, 0.4f) — 时针扫
5. BLOCK_NOTE_BLOCK_BELL (50t, 1.0f, 1.0f) — 涟漪
6. ENTITY_ELDER_GUARDIAN_CURSE (65t, 3.0f, 0.5f) — 撕裂
7. BLOCK_BEACON_DEACTIVATE (74t, 1.0f, 0.8f) — 收尾

### 阶段粒子数峰值
- 阶段 3（时针 + 三棱镜）: **606 粒/帧** ← 峰值
- 阶段 2（12 链稳定）: 360 粒/帧

### 几何参数
- 12 链塔: radius 5.0, count 12, segments 30
- 三棱镜: height 6.0, radius 3.0, rotation 0.15/t
- 涟漪: 3 层, radius 2.0/4.0/6.0, 向心收缩
- 中心光柱: 无（用三棱镜代替）

---

## ☠ 3. Kill（灭杀）— 70t / 3.5 秒

### 核心记忆点：**凋灵骷髅王**
3 棱镜组合（绕中心旋转）+ 凋灵头颅粒子 + **30 格凋灵柱** + 4 层冲击波（白→红+青延迟）

### 调色板
- DARK_RED (100,10,10) / BLOOD_RED (180,0,0) / BLACK_RED (40,0,0) / DARK_GRAY (40,40,40)

### 阶段时序

#### 阶段 1: 0-10t — 暗黑开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | ENTITY_WITHER_SPAWN (0.6f, 0.5f) | — |
| 0-3t | 30 颗 LARGE_SMOKE 黑雾从中心喷涌 | 30 粒 |
| 4-7t | renderGroundCracks（36 条，maxRadius 12.0, visibility 0.6, BLACK_RED）| 252 粒 |
| 8-10t | 4 层冲击波（黑红）0→4 格 | 64 粒/层 |

#### 阶段 2: 10-25t — 3 棱镜轨道
| tick | 内容 | 参数 |
|------|------|------|
| 10-15t | 3 个三棱镜从中心向外推（radius 0.0→3.0）| 3 × 200 = 600 粒/帧 |
| 15-25t | 3 个三棱镜绕中心轨道旋转（orbitR=4.0, angle=t*0.18）| 600 粒/帧 |

**三棱镜参数**: drawPrism(angle, height=6.0, radius=2.0, BLOOD_RED, 1.6f)

#### 阶段 3: 25-40t — 凋灵柱升起
| tick | 内容 | 参数 |
|------|------|------|
| 25-30t | 中心 30 格黑紫光柱（半径 0.5，60 段）| 60 粒/帧 |
| 30-35t | 凋灵头颅粒子（SOUL_FIRE_FLAME × 30，绕柱旋转）| 30 粒/帧 |
| 35-40t | 12 颗凋灵头骨粒子（半径 1.5 球壳）| 12 粒/帧 |

#### 阶段 4: 40-55t — 灭杀爆发
| tick | 内容 | 参数 |
|------|------|------|
| 40-45t | 200 颗 LARGE_SMOKE 中心爆裂 | 200 粒 |
| 45-50t | 500 颗随机黑红 DUST 散射（球壳 r=1.0→6.0）| 500 粒 |
| 50-55t | 中心黑紫能量球（BLAST 实心球，r=1.0→2.5）| 100 粒/帧 |

#### 阶段 5: 55-65t — 4 层冲击波
| tick | 内容 | 参数 |
|------|------|------|
| 55-57t | 冲击波 1（白）0→8 格 | 64 粒 |
| 58-60t | 冲击波 2（红）0→12 格 | 96 粒 |
| 60-62t | 冲击波 3（青延迟）0→16 格 | 128 粒 |
| 62-65t | 冲击波 4（黑红收尾）8→20 格 | 160 粒 |

#### 阶段 6: 65-70t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 65-67t | ENTITY_GENERIC_EXPLODE × 2 (1.0f, 0.5f) | — |
| 67-70t | ENTITY_WITHER_DEATH (1.0f, 1.0f) + 钟声 + 裂纹淡出 | — |

### 音效清单（7 个）
1. ENTITY_WITHER_SPAWN (0t, 0.6f, 0.5f) — 开屏
2. BLOCK_BEACON_AMBIENT (10t, 2.5f, 0.4f) — 棱镜
3. ENTITY_LIGHTNING_BOLT_THUNDER (25t, 8.0f, 0.7f) — 凋灵柱
4. ENTITY_GENERIC_EXPLODE (40t, 6.0f, 0.6f) — 灭杀爆发
5. ENTITY_GENERIC_EXPLODE (55t, 4.0f, 0.6f) — 冲击波 1
6. ENTITY_WITHER_DEATH (67t, 1.0f, 1.0f) — 凋零死
7. UI_TOAST_CHALLENGE_COMPLETE (70t, 1.0f, 1.0f) — 完成

### 阶段粒子数峰值
- 阶段 4（灭杀爆发）: **800 粒/帧** ← 峰值
- 阶段 2（3 棱镜轨道）: 600 粒/帧

### 几何参数
- 3 棱镜轨道: orbitR 4.0, height 6.0, radius 2.0
- 凋灵柱: height 30.0, radius 0.5
- 4 层冲击波: radius 8/12/16/20, colors 白/红/青/黑红
- 裂纹: 36 条 × 12.0 格

---

## ⛓ 4. Bind（禁锢）— 70t / 3.5 秒

### 核心记忆点：**锁链囚笼**
12 锁链升级版（**5.0 格半径，每道 30 段**）+ 8 束缚圈 + 中心锁扣 + 黑雾喷涌

### 调色板
- DARK_GRAY (40,40,40) / LIGHT_GRAY (180,180,180) / DARK_RED (100,10,10) / BLOOD (180,0,0)

### 阶段时序

#### 阶段 1: 0-10t — 暗黑开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | BLOCK_CHAIN_PLACE (1.0f, 0.5f) | — |
| 0-3t | 30 颗 LARGE_SMOKE 中心喷涌 | 30 粒 |
| 4-7t | 4 层冲击波（暗灰+红）0→4 格 | 64 粒/层 |
| 8-10t | 12 链底部锚点（12 个深灰小圆点）| 12 粒 |

#### 阶段 2: 10-25t — 12 锁链延伸
| tick | 内容 | 参数 |
|------|------|------|
| 10-13t | 12 锁链第 1 批（4 道铁链向外延伸）| 4 × 30 = 120 粒 |
| 14-17t | 12 锁链第 2 批（4 道铁链）| 120 粒 |
| 18-21t | 12 锁链第 3 批（4 道铁链）| 120 粒 |
| 22-25t | 12 锁链稳定显示（每 tick 刷新）| 360 粒/帧 |

**链参数**: CHAIN_RADIUS=5.0, CHAIN_COUNT=12, CHAIN_SEGMENTS=30

#### 阶段 3: 25-40t — 8 束缚圈收紧
| tick | 内容 | 参数 |
|------|------|------|
| 25-30t | 8 束缚圈从 r=4.0 收紧到 r=3.0（逆向旋 5°/t）| 8 粒/圈 × 8 圈 = 64 粒/帧 |
| 30-35t | 8 束缚圈 r=3.0 收紧到 r=2.0 | 64 粒/帧 |
| 35-40t | 8 束缚圈 r=2.0 收紧到 r=1.5 + 6 束缚纹路 | 64 + 36 = 100 粒/帧 |

**束缚纹路**: 6 道约束线从中心向 6 方向延伸（5.0 格，每道 20 段）

#### 阶段 4: 40-55t — 中心锁扣
| tick | 内容 | 参数 |
|------|------|------|
| 40-45t | 中心粗十字（半径 0.5，4 道 DAMAGE_INDICATOR）| 4 粒/帧 × 8 = 32 粒 |
| 45-50t | 12 锁链向内收紧（CHAIN_RADIUS 5.0→3.0）| 360 粒/帧 |
| 50-55t | 4 道红伤粒子（半径 0.5→2.0 球壳，DAMAGE_INDICATOR）| 50 粒/帧 |

#### 阶段 5: 55-65t — 囚笼成型
| tick | 内容 | 参数 |
|------|------|------|
| 55-60t | renderGroundCracks（36 条，maxRadius 10.0, visibility 0.6, DARK_RED）| 252 粒 |
| 60-65t | 4 层冲击波（暗灰→红）0→12 格 | 64 粒/层 |

#### 阶段 6: 65-70t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 65-67t | BLOCK_IRON_DOOR_CLOSE × 2 (1.0f, 0.6f) | — |
| 67-70t | BLOCK_CHAIN_BREAK (1.0f, 0.5f) + 钟声 + 裂纹淡出 | — |

### 音效清单（7 个）
1. BLOCK_CHAIN_PLACE (0t, 1.0f, 0.5f) — 开屏
2. BLOCK_CHAIN_PLACE (10t, 1.0f, 0.8f) — 12 锁链
3. BLOCK_IRON_DOOR_CLOSE (25t, 1.0f, 0.6f) — 束缚圈
4. ENTITY_ELDER_GUARDIAN_CURSE (40t, 3.0f, 0.5f) — 中心锁扣
5. ENTITY_GENERIC_EXPLODE 小 (55t, 1.0f, 0.5f) — 囚笼成型
6. BLOCK_IRON_DOOR_CLOSE (65t, 1.0f, 0.6f) — 收尾
7. BLOCK_CHAIN_BREAK (67t, 1.0f, 0.5f) — 锁扣合拢

### 阶段粒子数峰值
- 阶段 2（12 锁链稳定）: 360 粒/帧
- 阶段 4（中心锁扣）: **440 粒/帧** ← 峰值

### 几何参数
- 12 锁链: radius 5.0, count 12, segments 30
- 8 束缚圈: r=4.0→1.5, 收紧 0.25/帧
- 6 束缚纹路: length 5.0, segments 20
- 中心锁扣: 十字 0.5, 4 道红伤 r=0.5→2.0
- 4 层冲击波: radius 8/10/11/12, colors 暗灰/灰/灰红/红

---

## ☀ 5. Weather（天象）— 75t / 3.75 秒

### 核心记忆点：**天地变色**
6 道云环（半径 6.0→3.0）+ 太阳/雨滴转换 + **20 格天雷柱** + 风向龙卷（螺旋粒子上升）

### 调色板
- CYAN (0,200,200) / GOLD (220,180,60) / WHITE (255,255,255) / DEEP_BLUE (20,40,120)

### 阶段时序

#### 阶段 1: 0-10t — 风云开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | WEATHER_RAIN (1.0f, 0.8f) | — |
| 0-3t | 30 颗 CLOUD 中心喷涌 | 30 粒 |
| 4-7t | 4 层冲击波（青+金）0→4 格 | 64 粒/层 |
| 8-10t | 6 道云环底部锚点（6 个青色小圆点）| 6 粒 |

#### 阶段 2: 10-25t — 6 道云环
| tick | 内容 | 参数 |
|------|------|------|
| 10-13t | 云环 1（半径 6.0，CYAN）| 60 粒 CLOUD |
| 13-16t | 云环 2（半径 5.0，GOLD）| 60 粒 CLOUD |
| 16-19t | 云环 3（半径 4.0，WHITE）| 60 粒 CLOUD |
| 19-22t | 云环 4（半径 3.5，DEEP_BLUE）| 60 粒 CLOUD |
| 22-25t | 云环 5-6（半径 3.0 + 2.5，混合色）| 120 粒 CLOUD |

#### 阶段 3: 25-40t — 太阳/雨滴切换
| tick | 内容 | 参数 |
|------|------|------|
| 25-30t | **晴天模式**: 24 颗太阳粒子（半径 1.5 球壳，GOLD 球）| 24 粒/帧 |
| 30-35t | **雨滴模式**: 64 颗 RAIN_DROP 从 10 格高向下倾盆 | 64 粒/帧 |
| 35-40t | **混合模式**: 12 颗太阳 + 32 颗雨滴交替 | 44 粒/帧 |

#### 阶段 4: 40-55t — 20 格天雷柱
| tick | 内容 | 参数 |
|------|------|------|
| 40-45t | 中心 20 格天雷柱（紫白交替，半径 0.4，40 段）| 40 粒/帧 |
| 45-50t | 顶部炸 30 颗 ELECTRIC_SPARK | 30 粒 |
| 50-55t | 3 道水平闪电（每道 30 段，半径 4.0）| 90 粒/帧 |

#### 阶段 5: 55-65t — 风向龙卷
| tick | 内容 | 参数 |
|------|------|------|
| 55-60t | 螺旋粒子上升（300 颗 CLOUD 沿螺旋路径 r=2.0→1.0，h=0→10）| 300 粒 |
| 60-65t | renderGroundCracks（36 条，maxRadius 8.0, visibility 0.6, DEEP_BLUE）| 252 粒 |

#### 阶段 6: 65-75t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 65-67t | ENDERMAN_TELEPORT (0.6f, 1.2f) | — |
| 67-70t | ENTITY_LIGHTNING_BOLT_THUNDER (8.0f, 0.7f) — 雷声延迟 | — |
| 70-75t | BLOCK_BEACON_AMBIENT + 钟声 | — |

### 音效清单（7 个）
1. WEATHER_RAIN (0t, 1.0f, 0.8f) — 开屏
2. WEATHER_RAIN_ABOVE (10t, 1.0f, 0.6f) — 云环
3. ENDERMAN_TELEPORT (25t, 0.6f, 1.2f) — 切换
4. ENTITY_LIGHTNING_BOLT_THUNDER (40t, 8.0f, 0.7f) — 天雷柱
5. ENTITY_LIGHTNING_BOLT_THUNDER (50t, 4.0f, 0.7f) — 闪电
6. ENDERMAN_TELEPORT (65t, 0.6f, 1.0f) — 龙卷
7. BLOCK_BEACON_AMBIENT (70t, 2.5f, 0.4f) — 收尾

### 阶段粒子数峰值
- 阶段 5（螺旋粒子上升）: **552 粒/帧** ← 峰值
- 阶段 3（雨滴模式）: 64 粒/帧

### 几何参数
- 6 道云环: radius 6.0/5.0/4.0/3.5/3.0/2.5
- 太阳粒子: 24 颗, radius 1.5 球壳
- 雨滴: 64 颗/帧, height 10
- 天雷柱: height 20.0, radius 0.4
- 3 道水平闪电: radius 4.0, 30 段
- 龙卷: 300 颗, r=2.0→1.0, h=0→10

---

## ✦ 6. Give（赐予）— 65t / 3.25 秒（最短）

### 核心记忆点：**神圣五星**
正 5 角星（半径 5.0）+ 中心宝珠（半径 1.5）+ 物品环射（50 颗 ENTITY_ITEM）+ **25 格神圣光柱**

### 调色板
- WHITE (255,255,255) / GOLD (220,180,60) / LIGHT_GOLD (255,220,120)

### 阶段时序

#### 阶段 1: 0-8t — 神圣开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | ENTITY_ITEM_PICKUP (0.8f, 1.5f) | — |
| 0-3t | 30 颗 END_ROD 中心喷涌 | 30 粒 |
| 4-7t | 4 层冲击波（白+金）0→4 格 | 64 粒/层 |
| 8t | 5 角星底部锚点（5 个金色小圆点）| 5 粒 |

#### 阶段 2: 8-20t — 正 5 角星
| tick | 内容 | 参数 |
|------|------|------|
| 8-12t | 5 角星顶点（5 颗金珠，半径 5.0）| 5 粒/帧 |
| 12-16t | 5 角星连线（每条 8 段，GOLD）| 5 × 8 = 40 粒/帧 |
| 16-20t | 5 角星稳定显示（每 tick 刷新）| 5 + 40 = 45 粒/帧 |

#### 阶段 3: 20-35t — 中心宝珠
| tick | 内容 | 参数 |
|------|------|------|
| 20-25t | 中心宝珠（半径 1.5，24 段球壳）| 24 粒/帧 |
| 25-30t | 螺旋上升粒子（50 颗 END_ROD 沿螺旋路径 r=1.5→0.5，h=0→5）| 50 粒 |
| 30-35t | 宝珠脉动（半径 1.5→2.0→1.5）| 24 粒/帧 |

#### 阶段 4: 35-50t — 物品环射
| tick | 内容 | 参数 |
|------|------|------|
| 35-40t | 50 颗物品粒子（ENTITY_ITEM）从中心向外环射（8 方向）| 50 粒 |
| 40-45t | 8 道金色光环（每道 6 段，半径 1.0→5.0）| 48 粒/帧 |
| 45-50t | 8 道光环稳定（每 tick 刷新）| 48 粒/帧 |

#### 阶段 5: 50-60t — 25 格神圣光柱
| tick | 内容 | 参数 |
|------|------|------|
| 50-55t | 中心 25 格金色光柱（半径 0.5，50 段）| 50 粒/帧 |
| 55-60t | 顶端炸 100 颗 HEART（半径 1.0→3.0 球壳）| 100 粒 |

#### 阶段 6: 60-65t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 60-62t | renderGroundCracks（36 条，maxRadius 8.0, visibility 0.6, GOLD）| 252 粒 |
| 62-65t | PLAYER_LEVELUP (1.0f, 1.8f) + 钟声 + 裂纹淡出 | — |

### 音效清单（7 个）
1. ENTITY_ITEM_PICKUP (0t, 0.8f, 1.5f) — 开屏
2. BLOCK_BEACON_ACTIVATE (8t, 0.8f, 1.2f) — 5 角星
3. BLOCK_NOTE_BLOCK_BELL (20t, 1.0f, 1.0f) — 宝珠
4. ENTITY_PLAYER_LEVELUP (35t, 1.0f, 1.5f) — 物品环射
5. BLOCK_NOTE_BLOCK_BELL (40t, 1.0f, 1.5f) — 光环
6. ENTITY_PLAYER_LEVELUP (55t, 1.0f, 1.8f) — 神圣光柱
7. UI_TOAST_CHALLENGE_COMPLETE (60t, 1.0f, 1.0f) — 完成

### 阶段粒子数峰值
- 阶段 5（25 格神圣光柱）: **150 粒/帧** ← 峰值
- 阶段 4（物品环射）: 98 粒/帧

### 几何参数
- 5 角星: radius 5.0, vertices 5
- 中心宝珠: radius 1.5, segments 24
- 物品环射: 50 颗, 8 方向
- 8 道光环: radius 1.0→5.0, segments 6
- 神圣光柱: height 25.0, radius 0.5

---

## ☆ 7. Summon（召唤）— 70t / 3.5 秒

### 核心记忆点：**召唤之门**
倒 5 芒星（半径 5.0）+ 传送门球壳（半径 3.0）+ 实体上涌（20 颗 ENTITY_EFFECT）+ **30 格黑紫光柱**

### 调色板
- MAGENTA (220,0,180) / PURPLE (120,40,200) / DEEP_PURPLE (60,0,100)

### 阶段时序

#### 阶段 1: 0-10t — 神秘开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | ENDERMAN_TELEPORT (1.0f, 1.2f) | — |
| 0-3t | 30 颗 PORTAL 中心喷涌 | 30 粒 |
| 4-7t | 4 层冲击波（品红+紫）0→4 格 | 64 粒/层 |
| 8-10t | 5 芒星底部锚点（5 个紫色小圆点）| 5 粒 |

#### 阶段 2: 10-25t — 倒 5 芒星
| tick | 内容 | 参数 |
|------|------|------|
| 10-14t | 5 芒星顶点（5 颗紫珠，半径 5.0）| 5 粒/帧 |
| 14-18t | 5 芒星连线（每条 8 段，PURPLE）| 5 × 8 = 40 粒/帧 |
| 18-22t | 5 芒星稳定显示 | 45 粒/帧 |
| 22-25t | 5 芒星旋转（angle +0.1/t）| 45 粒/帧 |

#### 阶段 3: 25-40t — 传送门球壳
| tick | 内容 | 参数 |
|------|------|------|
| 25-30t | 球壳（半径 3.0，48 段）| 48 粒/帧 |
| 30-35t | 30 颗 PORTAL 粒子（球壳内随机分布）| 30 粒/帧 |
| 35-40t | 黑紫旋转（球壳 + PORTAL 同步旋转）| 78 粒/帧 |

#### 阶段 4: 40-55t — 实体上涌
| tick | 内容 | 参数 |
|------|------|------|
| 40-45t | 20 颗 ENTITY_EFFECT 从中心向上涌（h=0→3.0）| 20 粒/帧 |
| 45-50t | 50 颗 LAVA_DRIP 中心爆裂 | 50 粒 |
| 50-55t | 6 道逆向旋转环（半径 2.0→4.0 收缩，逆向旋）| 96 粒/帧 |

#### 阶段 5: 55-65t — 30 格黑紫光柱
| tick | 内容 | 参数 |
|------|------|------|
| 55-60t | 中心 30 格黑紫光柱（半径 0.5，60 段）| 60 粒/帧 |
| 60-65t | 顶端炸 100 颗 MAGENTA 粒子（半径 1.0→3.0 球壳）| 100 粒 |

#### 阶段 6: 65-70t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 65-67t | BLOCK_PORTAL_AMBIENT (1.0f, 0.8f) | — |
| 67-70t | BLOCK_PORTAL_TRIGGER (1.0f, 1.0f) + 钟声 + 裂纹淡出 | — |

### 音效清单（7 个）
1. ENDERMAN_TELEPORT (0t, 1.0f, 1.2f) — 开屏
2. ENDERMAN_TELEPORT (10t, 1.0f, 0.8f) — 5 芒星
3. BLOCK_PORTAL_AMBIENT (25t, 1.0f, 0.8f) — 球壳
4. ENDERMAN_TELEPORT (40t, 1.0f, 1.0f) — 实体上涌
5. WITHER_SPAWN 小 (50t, 0.6f, 0.5f) — 逆向旋转
6. BLOCK_PORTAL_TRIGGER (55t, 1.0f, 1.0f) — 黑紫光柱
7. UI_TOAST_CHALLENGE_COMPLETE (65t, 1.0f, 1.0f) — 完成

### 阶段粒子数峰值
- 阶段 5（30 格黑紫光柱）: **160 粒/帧** ← 峰值
- 阶段 4（6 道逆向旋转）: 146 粒/帧

### 几何参数
- 5 芒星: radius 5.0, vertices 5
- 传送门球壳: radius 3.0, segments 48
- 实体上涌: 20 颗, h=0→3.0
- 6 道逆向旋转: radius 2.0→4.0, 逆向旋
- 黑紫光柱: height 30.0, radius 0.5

---

## ✧ 8. Resurrect（不灭）— 80t / 4.0 秒（最长）

### 核心记忆点：**凤凰涅槃**
莲花台 + **6 道金羽**（高度 8.0，每道 50 段）+ **100 格圣光柱**（最长）+ 凤凰尖啸 + 12 道彩虹光束

### 调色板
- DEEP_GOLD (160,120,30) / GOLD (220,180,60) / WHITE_GOLD (255,240,180) / WHITE (255,255,255)

### 阶段时序

#### 阶段 1: 0-12t — 凤凰开屏
| tick | 内容 | 参数 |
|------|------|------|
| 0t | ENTITY_PHANTOM_AMBIENT (1.0f, 1.0f) | — |
| 0-3t | 30 颗 LAVA 中心喷涌 | 30 粒 |
| 4-7t | 4 层冲击波（金+白）0→4 格 | 64 粒/层 |
| 8-12t | 莲花台底部锚点（3 个金色小圆点）| 3 粒 |

#### 阶段 2: 12-28t — 莲花台浮现
| tick | 内容 | 参数 |
|------|------|------|
| 12-15t | 莲花台第 1 层（DEEP_GOLD，半径 0.5→0.7）| 12 段，size 0.8f |
| 15-18t | 莲花台第 2 层（GOLD，半径 0.9→1.1）| 16 段，size 0.9f |
| 18-21t | 莲花台第 3 层（WHITE_GOLD，半径 1.3→1.5）| 20 段，size 1.0f |
| 21-25t | 莲花台第 4 层（WHITE，半径 1.8→2.0）| 24 段，size 1.0f |
| 25-28t | 莲花台全开 + 30 颗 LAVA 上涌 | 30 粒 |

#### 阶段 3: 28-45t — 6 道金羽展开
| tick | 内容 | 参数 |
|------|------|------|
| 28-32t | 6 道金羽从中心向上展开（高度 8.0，每道 50 段）| 300 粒/帧 |
| 32-38t | 6 道金羽稳定（每 tick 旋转 5°）| 300 粒/帧 |
| 38-45t | 6 道金羽脉动（高度 8.0→10.0→8.0）| 300 粒/帧 |

**金羽参数**: FEATHER_COUNT=6, FEATHER_LENGTH=10.0, FEATHER_SEGMENTS=50, 旋转 0.087/t

#### 阶段 4: 45-65t — 100 格圣光柱
| tick | 内容 | 参数 |
|------|------|------|
| 45-50t | 中心 100 格金白光柱（半径 0.6，200 段）| 200 粒/帧 |
| 50-55t | 顶端炸 500 颗 HEART（半径 1.0→5.0 球壳）| 500 粒 |
| 55-65t | 4 层穹顶（金→白，radius 1.0→8.0 渐变）| 100 粒/层 × 4 |

#### 阶段 5: 65-75t — 凤凰展翅
| tick | 内容 | 参数 |
|------|------|------|
| 65-70t | 12 道彩虹光束（红橙黄绿青蓝紫，从中心向外 8.0 格）| 12 × 8 = 96 粒/帧 |
| 70-75t | renderGroundCracks（36 条，maxRadius 12.0, visibility 0.6, WHITE_GOLD）| 252 粒 |

#### 阶段 6: 75-80t — 收尾
| tick | 内容 | 参数 |
|------|------|------|
| 75-77t | PHANTOM_AMBIENT (1.0f, 1.0f) + 钟声 × 3（升调）| — |
| 77-80t | ENTITY_GENERIC_EXPLODE (1.0f, 0.5f) — 凤凰尖啸 + UI_TOAST | — |

### 音效清单（7 个）
1. ENTITY_PHANTOM_AMBIENT (0t, 1.0f, 1.0f) — 开屏
2. BLOCK_BEACON_AMBIENT (12t, 2.5f, 0.4f) — 莲花台
3. BLOCK_NOTE_BLOCK_BELL (28t, 1.0f, 1.0f) — 金羽 1
4. BLOCK_NOTE_BLOCK_BELL (38t, 1.0f, 1.2f) — 金羽 2
5. BLOCK_NOTE_BLOCK_BELL (45t, 1.0f, 1.5f) — 圣光柱
6. PHANTOM_AMBIENT (65t, 1.0f, 1.0f) — 凤凰展翅
7. ENTITY_GENERIC_EXPLODE (77t, 1.0f, 0.5f) — 凤凰尖啸

### 阶段粒子数峰值
- 阶段 4（100 格圣光柱）: **900 粒/帧** ← 全文档峰值
- 阶段 3（6 道金羽）: 300 粒/帧

### 几何参数
- 莲花台: 4 层, radius 0.5/0.9/1.3/1.8
- 6 道金羽: height 10.0, segments 50
- 100 格圣光柱: height 100.0, radius 0.6
- 12 道彩虹光束: 长度 8.0, 12 方向
- 4 层穹顶: radius 1.0/3.0/5.0/8.0, 颜色 金→白渐变

---

## 📊 8 个 spell 最终统一对比表

| Spell | 时长 | 主半径 | 棱镜 h | 中心柱 | 冲击波 | 裂纹 | 音效 | 总粒子峰值 | 独特记忆点 |
|-------|------|--------|--------|--------|--------|------|------|----------|----------|
| ❀ Heal | 70t | 5.0 | — | 6 格 | 4 层 10 格 | 36×8 | 8 | 260 | 生命之树 |
| ⌛ Time | 75t | 5.0 | 6.0 | — | 4 层 12 格 | 36×12 | 7 | 606 | 巨塔时钟 |
| ☠ Kill | 70t | 6.0 | 6.0 | 30 格凋灵柱 | 4 层 20 格 | 36×12 | 7 | 800 | 凋灵骷髅王 |
| ⛓ Bind | 70t | 5.0 | — | — | 4 层 12 格 | 36×10 | 7 | 440 | 锁链囚笼 |
| ☀ Weather | 75t | 6.0 | — | 20 格天雷柱 | 4 层 4 格 | 36×8 | 7 | 552 | 天地变色 |
| ✦ Give | 65t | 5.0 | — | 25 格神圣柱 | 4 层 4 格 | 36×8 | 7 | 150 | 神圣五星 |
| ☆ Summon | 70t | 5.0 | — | 30 格黑紫柱 | 4 层 4 格 | 36×8 | 7 | 160 | 召唤之门 |
| ✧ Resurrect | 80t | 5.0 | — | **100 格凤凰柱** | 4 层 4 格 | 36×12 | 7 | **900** | 凤凰涅槃 |

## 📈 量化对比（v1 → v3）

| 维度 | v1 (58694566) | v3 (设计) | 提升 |
|------|-------------|----------|------|
| 平均时长 | 32t | 72t | 2.25x |
| 平均主半径 | 1.7 | 5.3 | 3.1x |
| 棱镜 height | 1.0-1.5 | 5.5-7.0 | 4-7x |
| 中心光柱平均 | 8.6 (仅 Resurrect) | 24.4 (7/8 spell) | 2.8x |
| 冲击波 | 0 | 8/8 | ∞ |
| 地面裂纹 | 0 | 8/8 | ∞ |
| 多层穹顶 | 1-2 层 | 3+ 层 | 2-3x |
| 平均总粒子峰值 | 150 | 484 | 3.2x |
| 平均音效 | 1.5 | 7 | 4.7x |

## 🛠 代码改动量估算

| 文件 | 改动 |
|------|------|
| `src/main/java/com/magic/spell/visual/SpellVisual.java` | +80 行（4 个新方法）|
| `src/main/java/com/magic/spell/visual/HealVisual.java` | 30→200 行 (+170) |
| `src/main/java/com/magic/spell/visual/TimeVisual.java` | 30→220 行 (+190) |
| `src/main/java/com/magic/spell/visual/KillVisual.java` | 30→230 行 (+200) |
| `src/main/java/com/magic/spell/visual/BindVisual.java` | 35→230 行 (+195) |
| `src/main/java/com/magic/spell/visual/WeatherVisual.java` | 35→240 行 (+205) |
| `src/main/java/com/magic/spell/visual/GiveVisual.java` | 30→200 行 (+170) |
| `src/main/java/com/magic/spell/visual/SummonVisual.java` | 35→230 行 (+195) |
| `src/main/java/com/magic/spell/visual/ResurrectVisual.java` | 35→250 行 (+215) |
| `src/main/java/com/magic/util/ParticleUtil.java` | +30 行（粒子计数工具）|
| **总计** | **+1570 行** (1800→3370) |

## 📋 工作流

1. **基类先动**：SpellVisual +80 行（4 个新工具方法）
2. **逐个 visual 重写**：先 Heal（最简单），编译验证；再 Kill（最复杂），编译验证；再批量 6 个
3. **每 2 个 spell 编译一次**：避免最后才发现错误
4. **最终验证**：
   - 删除 `target/Magic-2.0.0-SNAPSHOT.jar` 强制重编
   - mvn -o -DskipTests package
   - 字节级 diff：8 visual 全 DIFF + SpellVisual DIFF + ParticleUtil DIFF
5. **发浅色测试 jar**

## ⏳ 时间估算

- 写基类工具：15 分钟
- 写 Heal + Kill：30 分钟
- 编译验证 1：5 分钟
- 写 Bind + Weather + Give + Summon：60 分钟
- 写 Resurrect（最复杂）：20 分钟
- 编译验证 2 + 字节级 diff：10 分钟
- 发浅色 jar：5 分钟
- **总计：~2.5 小时**

---

*本设计文档作为 v3 详细方案，浅色点头后开始实施。*
*设计者：纳西妲 / 时间：2026-06-29 14:05*
