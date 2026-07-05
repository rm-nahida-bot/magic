# Magic 2.0 法阵设计文档

> **设计原则**：对标 PrismShow 规模（5 阶段时序 + 12 链时钟塔 + 多层穹顶 + 5+ 音效）
> **版本基线**: Magic 1.0 v1-final（24 java 文件，81403 字节）
> **设计者**: 纳西妲
> **创建时间**: 2026-06-27 23:50

---

## 8 个 spell 的法阵设计

### 1. ❀ 治愈 (Heal) — 30t — 6 瓣花 + 圣光十字 + 4 精灵球
- **几何**: 6 瓣花（每瓣 3 颗粒子）+ 4 颗 ENTITY_EFFECT 精灵球轨道 + 中心医疗十字
- **时序**:
  - 0-5t: 圣光开屏（HAPPY_VILLAGER 20 粒）
  - 5-15t: 6 瓣花绽放（petalScale 1.0→0.6）+ 4 精灵球轨道
  - 15-25t: 中心医疗十字 + 上涌光柱
  - 25-30t: 收尾 HEART + 金色穹顶 120 粒
- **主色**: DEEP_GREEN → LIGHT_GREEN → GOLD
- **音效**: BLOCK_BEACON_AMBIENT（温柔） + ENTITY_PLAYER_LEVELUP（高潮）

### 2. ☀ 天象 (Weather) — 35t — 太阳/雨滴转换法阵
- **几何**: 24 颗太阳粒子（晴天模式）或 64 颗雨滴（雨天模式） + 6 道云环 + 中心光柱
- **时序**:
  - 0-5t: 圆形法阵底座 + 6 道云环
  - 5-20t: 太阳绽放 / 雨滴倾盆（粒子向下）
  - 20-30t: 天空层云环（穹顶）
  - 30-35t: 收尾天气切换音
- **主色**: 晴天 CYAN + GOLD，雨天 DEEP_BLUE + WHITE
- **音效**: ENTITY_LIGHTNING_THUNDER + WEATHER_RAIN

### 3. ⌛ 时流 (Time) — 30t — 12 链时钟塔法阵（PrismShow 同款）
- **几何**: 12 道金链时钟塔 + 12 刻度盘 + 旋转三棱镜（直接搬 PrismShow 时钟塔）
- **时序**:
  - 0-10t: 12 链时钟塔锁定（每 30° 一道）
  - 10-20t: 时针绕中心旋转 + 12 刻度盘高亮
  - 20-25t: 三棱镜浮现
  - 25-30t: 收尾旋转
- **主色**: PURPLE + GOLD + ORANGE（PrismShow 同款）
- **音效**: WARDEN_HEARTBEAT（锁定阶段） + BLOCK_BEACON_AMBIENT

### 4. ✦ 赐予 (Give) — 30t — 五角星 + 宝珠 + 物品爆出
- **几何**: 5 角星（顶点直接连线）+ 中心宝珠（闪光） + 物品实体环
- **时序**:
  - 0-8t: 五角星旋转绽放
  - 8-18t: 中心宝珠脉动
  - 18-25t: 物品实体从中心向外环射
  - 25-30t: 收尾 TOTEM 闪光
- **主色**: WHITE + GOLD + LIGHT_GRAY
- **音效**: ENTITY_ITEM_PICKUP + BLOCK_BEACON_ACTIVATE

### 5. ☆ 召唤 (Summon) — 35t — 五芒星 + 召唤门 + 实体上涌
- **几何**: 5 芒星（顶点+连线）+ 中心传送门（球壳 24 段）+ 实体上涌
- **时序**:
  - 0-10t: 五芒星底座
  - 10-20t: 中心传送门球壳脉动
  - 20-28t: 实体从中心上涌
  - 28-35t: 收尾 TOTEM 闪光 + 圣光
- **主色**: MAGENTA + PURPLE + WHITE
- **音效**: ENTITY_ENDERMAN_TELEPORT + BLOCK_PORTAL_TRAVEL

### 6. ☠ 灭杀 (Kill) — 30t — 三棱镜（drawPrism）+ 死亡 X + 骨灰下沉
- **几何**: 6 顶点三棱镜（PrismShow drawPrism）+ 3 底边 12 段 + 3 顶边 12 段 + 24 中环 + 18 顶环 + 死亡 X
- **时序**:
  - 0-8t: 倒五芒 + 3 圈逆向旋环
  - 8-18t: 三棱镜下降 + 死亡 X 裂开
  - 18-25t: 黑紫穹顶 + 4 颗骨灰下沉
  - 25-30t: 收尾黑雾爆裂 + EXPLOSION
- **主色**: DARK_RED + BLACK_PURPLE + BLOOD
- **音效**: ENTITY_WITHER_SPAWN + ENTITY_GENERIC_EXPLODE

### 7. ⛓ 禁锢 (Bind) — 35t — 12 锁链法阵（暗红版时钟塔）
- **几何**: 12 道暗红锁链（PrismShow 12 链时钟塔变体，换暗红）+ 6 道束缚圈 + 中心锁扣
- **时序**:
  - 0-12t: 12 锁链从中心向外延伸（每 tick 一道链）
  - 12-22t: 6 道束缚圈收紧（半径 2.0→1.0）
  - 22-30t: 中心锁扣合拢
  - 30-35t: 收尾缠绕粒子
- **主色**: DARK_GRAY + DARK_RED + LIGHT_GRAY
- **音效**: BLOCK_IRON_DOOR_CLOSE + BLOCK_CHAIN_PLACE

### 8. ✧ 不灭 (Resurrect) — 35t — 凤凰 + 圣光柱 + 莲花台
- **几何**: 6 道金羽（凤凰翼）+ 中心圣光柱（60 格高 SOFT_CYAN）+ 莲花台（3 层同心圆）
- **时序**:
  - 0-8t: 莲花台浮现（3 层同心圆）
  - 8-20t: 6 道金羽从中心向外延伸
  - 20-28t: 中心圣光柱 + 凤凰尖啸
  - 28-35t: 收尾圣光 + HEART 粒子
- **主色**: GOLD + WHITE + SOFT_CYAN
- **音效**: ENTITY_PHANTOM_AMBIENT + UI_TOAST_CHALLENGE_COMPLETE

---

## 通用原则

### 5 阶段时序（参考 PrismShow v7.1）
所有 spell 演出时序参考 PrismShow 的 5 阶段：
- **PREPARE** (0-15%): 开屏闪光 + 底座浮现
- **CHARGE** (15-50%): 主几何构建 + 粒子聚集
- **PEAK** (50-80%): 高潮阶段 + 多层穹顶
- **CAST** (80-95%): 效果触发 + 爆发
- **DISSIPATE** (95-100%): 消散 + 收尾

### 音效策略
- 每个 spell 至少 2 个音效（开始 + 高潮）
- 高潮音效音量 1.0-2.0（PrismShow 同款）
- 开屏音效音量 0.5-1.0（轻柔）

### 调色板
- 8 个 spell 各自独立调色板（不共享）
- 主色 + 辅色 + 高光色 3 色组合
- 渐变方向：phase 0..1 从深→亮

---

## 不破坏 1.0 已认可的设计

- 保留 1.0 已有 6 瓣花 / 倒五芒 / 12 链塔 / 4 精灵球 等视觉记忆点
- 在 1.0 基础上添加多阶段时序 + 音效 + 额外层
- 1.0 已用的图元（drawLine/drawCircle/drawStar/drawPolygon/drawRadialSpokes）保持不变

---

## 待浅色反馈

- [ ] 30t 时长是否合适（还是延长到 40-50t 对标 PrismShow 9 秒）
- [ ] 音效音量是否合适（PrismShow 用 6.0f / 2.5f）
- [ ] 是否需要分阶段触发（PrismShow 是连续 180t 时序）
