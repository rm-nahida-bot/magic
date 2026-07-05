package io.nahida.magic.command;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.api.SpellRegistry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpellCommand implements CommandExecutor {
    private final MagicPlugin plugin;
    private final SpellRegistry registry;
    public SpellCommand(MagicPlugin plugin, SpellRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("§c仅玩家可用");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("list")) {
            var known = plugin.getDataStore().getKnownSpells(p);
            p.sendMessage("§d=== 你的法术 (" + known.size() + "/" + registry.size() + ") ===");
            for (Spell s : registry.all()) {
                String tag = known.contains(s.id()) ? "§a✓" : "§c✗";
                p.sendMessage(tag + " §7Lv" + s.level() + " §b" + s.displayName() + " §7(" + s.id() + ")");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("learn")) {
            if (args.length < 2) { p.sendMessage("§7/spell learn <id>"); return true; }
            Spell s = registry.get(args[1]);
            if (s == null) { p.sendMessage("§c未知法术"); return true; }
            plugin.getDataStore().learnSpell(p, s.id());
            p.sendMessage("§a✦ 学习法术 §b" + s.displayName());
            return true;
        }
        if (args[0].equalsIgnoreCase("info")) {
            if (args.length < 2) { p.sendMessage("§7/spell info <id>"); return true; }
            Spell s = registry.get(args[1]);
            if (s == null) { p.sendMessage("§c未知法术"); return true; }
            p.sendMessage("§d=== " + s.displayName() + " ===");
            p.sendMessage("§7ID: §b" + s.id());
            p.sendMessage("§7等级: §b" + s.level());
            p.sendMessage("§7耗蓝: §b" + (int) s.baseCost());
            p.sendMessage("§7伤害: §b" + s.baseDamage());
            p.sendMessage("§7蓄力: §b" + s.usageTicks() + " tick");
            p.sendMessage("§7冷却: §b" + s.cooldownTicks() + " tick");
            return true;
        }
        return false;
    }
}
