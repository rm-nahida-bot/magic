package io.nahida.magic;

import io.nahida.magic.api.SpellRegistry;
import io.nahida.magic.barrage.BarrageManager;
import io.nahida.magic.altar.AltarListener;
import io.nahida.magic.command.MagicCommand;
import io.nahida.magic.formation.FormationManager;
import io.nahida.magic.command.SpellCommand;
import io.nahida.magic.command.WandCommand;
import io.nahida.magic.damage.MagicDamageHandler;
import io.nahida.magic.listener.WandSwapListener;
import io.nahida.magic.listener.CrystalPlaceListener;
import io.nahida.magic.listener.WandUseListener;
import io.nahida.magic.mana.ManaManager;
import io.nahida.magic.mana.ManaRegenTask;
import io.nahida.magic.spell.impl.AntiEntityDomainSpell;
import io.nahida.magic.spell.impl.BarrageSpell;
import io.nahida.magic.spell.impl.BaseMagicSpell;
import io.nahida.magic.spell.impl.ChargingSpell;
import io.nahida.magic.spell.impl.ExplosionSpell;
import io.nahida.magic.spell.impl.GoldenSpell;
import io.nahida.magic.spell.impl.HealthSpell;
import io.nahida.magic.spell.impl.LightBeamSpell;
import io.nahida.magic.spell.impl.LightningSpell;
import io.nahida.magic.spell.impl.MeteoriteSpell;
import io.nahida.magic.spell.impl.StarrySpell;
import io.nahida.magic.spell.impl.SwordFormationSpell;
import io.nahida.magic.spell.impl.SwordQiSpell;
import io.nahida.magic.storage.PlayerDataStore;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class MagicPlugin extends JavaPlugin {

    private static MagicPlugin instance;
    private ManaManager manaManager;
    private BarrageManager barrageManager;
    private PlayerDataStore dataStore;
    private MagicDamageHandler damageHandler;
    private FormationManager formationManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // 1. 初始化存储层
        this.dataStore = new PlayerDataStore(this);
        this.manaManager = new ManaManager(this, dataStore);
        this.barrageManager = new BarrageManager(this);
        this.damageHandler = new MagicDamageHandler(this);
        this.formationManager = new FormationManager(this);

        // 2. 注册 13 个法术（修复 B18：通过 SpellServices 注入依赖）
        SpellRegistry registry = SpellRegistry.get();
        registry.clear();
        io.nahida.magic.api.SpellServices services = new io.nahida.magic.api.SpellServices(
            manaManager, barrageManager, damageHandler, dataStore
        );
        for (io.nahida.magic.api.Spell s : new io.nahida.magic.api.Spell[] {
            new BaseMagicSpell(),
            new SwordQiSpell(),
            new ChargingSpell(),
            new HealthSpell(),
            new BarrageSpell(),
            new GoldenSpell(),
            new LightningSpell(),
            new LightBeamSpell(),
            new SwordFormationSpell(),
            new MeteoriteSpell(),
            new StarrySpell(),
            new AntiEntityDomainSpell(),
            new ExplosionSpell()
        }) {
            s.setup(services);
            registry.register(s);
        }

        // 3. 启动 tick 任务
        new ManaRegenTask(this, manaManager).runTaskTimer(this, 20L, 1L);
        barrageManager.start();
        formationManager.start();

        // 4. 注册 Listener
        getServer().getPluginManager().registerEvents(new WandUseListener(this, manaManager), this);
        getServer().getPluginManager().registerEvents(new WandSwapListener(this), this);
        getServer().getPluginManager().registerEvents(new AltarListener(), this);
        getServer().getPluginManager().registerEvents(new CrystalPlaceListener(), this);

        // 5. 注册命令
        registerCommands();

        getLogger().info("Magic3 enabled. Registered " + registry.size() + " spells: " + registry.ids());
    }

    @Override
    public void onDisable() {
        // 修复 P0-3：清理 SpellRegistry 防止 reload 残留
        SpellRegistry.get().clear();
        if (barrageManager != null) barrageManager.stop();
        if (formationManager != null) formationManager.stop();
        if (manaManager != null) manaManager.saveAll();
        // 清理所有未完成的 BukkitRunnable（Starry/AntiEntity 等）
        if (barrageManager != null) barrageManager.stop();
        getLogger().info("Magic3 disabled.");
    }

    private void registerCommands() {
        PluginCommand magic = getCommand("magic");
        if (magic != null) magic.setExecutor(new MagicCommand(this));
        PluginCommand wand = getCommand("wand");
        if (wand != null) wand.setExecutor(new WandCommand(this));
        PluginCommand spell = getCommand("spell");
        if (spell != null) spell.setExecutor(new SpellCommand(this, SpellRegistry.get()));
    }

    public static MagicPlugin getInstance() {
        return instance;
    }

    public ManaManager getManaManager() { return manaManager; }
    public BarrageManager getBarrageManager() { return barrageManager; }
    public PlayerDataStore getDataStore() { return dataStore; }
    public MagicDamageHandler getDamageHandler() { return damageHandler; }
    public FormationManager getFormationManager() { return formationManager; }
}
