package com.magic;

import com.magic.command.MagicCommand;
import com.magic.listener.ResurrectListener;
import com.magic.spell.SpellManager;
import com.magic.wand.WandListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class Magic extends JavaPlugin {

    private static Magic instance;
    private SpellManager spellManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.spellManager = new SpellManager(this);
        spellManager.registerAll();

        // 注册指令
        MagicCommand cmd = new MagicCommand(this);
        getCommand("magic").setExecutor(cmd);
        getCommand("magic").setTabCompleter(cmd);

        // 注册监听器
        getServer().getPluginManager().registerEvents(new WandListener(this), this);
        getServer().getPluginManager().registerEvents(new ResurrectListener(this), this);

        getLogger().info("Magic 已启用 - 8 种仪式阵法就绪");
    }

    @Override
    public void onDisable() {
        if (spellManager != null) {
            spellManager.cleanup();
        }
        getLogger().info("Magic 已禁用");
    }

    public static Magic getInstance() {
        return instance;
    }

    public SpellManager getSpellManager() {
        return spellManager;
    }
}