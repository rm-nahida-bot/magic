# 贡献者指南

> 欢迎为 Magic3 贡献法术 / 阵法 / 修复！

## 项目结构

```
src/main/java/io/nahida/magic/
├── api/              # 公共 API（接口、抽象基类、注册表）
├── spell/impl/       # 13 个法术实现
├── wand/             # 法杖
├── barrage/          # 弹幕
├── mana/             # 法力
├── formation/        # 阵法
├── altar/            # 祭坛
├── damage/           # 伤害
├── listener/         # 事件监听
├── command/          # 命令
└── storage/          # 数据持久化
```

## 快速开始

```bash
git clone <repo>
cd Magic3
mvn package -DskipTests
# 等待 BUILD SUCCESS
# 输出 target/Magic3-3.0.0.jar
```

## 添加一个新法术

### 第一步：创建类

在 `src/main/java/io/nahida/magic/spell/impl/MySpell.java` 创建：

```java
package io.nahida.magic.spell.impl;

import io.nahida.magic.api.AbstractSpell;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;

public class MySpell extends AbstractSpell {
    @Override public String id() { return "my_spell"; }
    @Override public String displayName() { return "我的法术"; }
    @Override public int level() { return 1; }                  // 法杖等级上限 1
    @Override public double baseCost() { return 20; }          // 蓝耗 20
    @Override public double baseDamage() { return 10; }         // 基础伤害 10
    @Override public int usageTicks() { return 40; }           // 蓄力 40 tick (2 秒)
    @Override public int cooldownTicks() { return 60; }        // 冷却 60 tick (3 秒)

    @Override
    public void cast(Player player, Action action) {
        var mana = svc().mana();                                // 通过 svc() 拿到服务
        if (!mana.consume(player, baseCost())) {
            player.sendMessage("§c法力不足");
            return;
        }
        // 你的逻辑
        for (var e : player.getNearbyEntities(10, 10, 10)) {
            if (e instanceof org.bukkit.entity.LivingEntity le && !e.equals(player)) {
                svc().damage().damage(player, le, baseDamage(), id());
            }
        }
    }
}
```

### 第二步：注册到主类

编辑 `src/main/java/io/nahida/magic/MagicPlugin.java`：

```java
// 在注册列表中加上你的类
for (io.nahida.magic.api.Spell s : new io.nahida.magic.api.Spell[] {
    new BaseMagicSpell(),
    // ...
    new MySpell()  // ← 加这里
}) {
    s.setup(services);
    registry.register(s);
}
```

### 第三步：编译 + 测试

```bash
mvn package -DskipTests
```

测试：
```
/spell info my_spell
# 应该显示你的法术信息

/magic list
# 应该显示 14 个法术（多了你的）
```

## 添加一个新阵法

### 创建类

`formation/impl/MyFormation.java`：

```java
package io.nahida.magic.formation.impl;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.formation.Formation;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class MyFormation extends Formation {
    public MyFormation(UUID owner, Location core, List<Location> crystals) {
        super(owner, core, crystals);
    }
    @Override public String id() { return "my_formation"; }
    @Override public String displayName() { return "§x✦ 我的阵法"; }
    @Override public int manaCostPerTick() { return 2; }
    @Override public double radius() { return 8; }

    @Override public void onActivate(Player owner) {
        owner.sendMessage(displayName() + " §7激活");
    }
    @Override public void onDeactivate(Player owner) {
        owner.sendMessage(displayName() + " §7失效");
    }

    @Override
    public void tick(Player owner) {
        // 每 2 tick 调用一次
        for (var e : core.getWorld().getNearbyEntities(core, radius(), radius(), radius())) {
            if (e instanceof org.bukkit.entity.LivingEntity le && !e.getUniqueId().equals(owner.getUniqueId())) {
                MagicPlugin.getInstance().getDamageHandler().damage(owner, le, 2, id());
            }
        }
    }
}
```

### 注册到 FormationManager

```java
formation = switch (type) {
    case IRON_BLOCK -> new DefendFormation(...);
    // ...
    case NETHERITE_BLOCK -> new MyFormation(...);  // ← 新核心
    default -> null;
};
```

## 代码风格

### 命名

- 类名：`PascalCase`（如 `MagicWand`）
- 方法名：`camelCase`（如 `getMana`）
- 常量：`UPPER_SNAKE_CASE`（如 `DEFAULT_MAX_MANA`）

### 注释

- 公开 API 必须有 Javadoc
- 复杂算法标注作者和思路
- 修复的 bug 加 `// 修复 B<N>：...` 注释

### 错误处理

```java
// ✅ 好：优雅检查
if (!mana.consume(player, baseCost())) {
    player.sendMessage("§c法力不足");
    return;
}

// ✅ 好：玩家离线处理
if (!player.isOnline()) { 
    cancel(); 
    return; 
}

// ❌ 差：直接触发 NPE
player.getWorld().spawnParticle(...);  // 玩家退出后会 NPE
```

### 异步 / 同步

- 大多数法术逻辑在主线程执行
- 性能密集型操作用 `Bukkit.getScheduler().runTaskTimer`
- 玩家状态判断放到 runnable 顶部

## 测试

### 手动测试清单

每个新法术贡献时，请验证：

- [ ] 学习：`/spell learn <id>`
- [ ] 蓝耗：法力不够时显示"法力不足"
- [ ] 蓄力：松开右键后无动作（蓄力不够 100%）
- [ ] 释放：满蓄力后正确触发
- [ ] 视觉：粒子是否合理
- [ ] 在线：玩家退出后法术不持续
- [ ] 伤害：对僵尸等有效
- [ ] 销毁：玩家退出法术应清理资源

### 单元测试（TODO）

未来添加 Mockito 单测。当前靠集成测试。

## 提交流程

```bash
# 1. fork + 分支
git checkout -b feat/my-spell

# 2. 写代码 + 自测
mvn package

# 3. commit
git add -A
git commit -m "feat: 新增法术 my_spell"

# 4. push + PR
git push origin feat/my-spell
# 在 GitHub 上开 Pull Request
```

### Commit 规范

- `feat:` 新功能
- `fix:` 修复 bug
- `docs:` 文档
- `refactor:` 重构（不改功能）
- `style:` 代码格式
- `test:` 测试

例：
```
feat: 新增 my_spell 法术（Lv1，远程攻击）
fix: 修复玩家退出时法术持续 NPE (#5)
docs: 更新 README 增加部署步骤
```

## 已知限制

| 项 | 状态 |
|---|---|
| 单元测试 | TODO |
| Folia 支持 | 理论可行，需测试 |
| 自定义方块 | 暂未实现（用原版方块模拟阵法核心）|
| 动画/特效 | 简单（Particle API）|

## 反馈方式

- GitHub Issues
- QQ：2846390592
- 群：529674493
