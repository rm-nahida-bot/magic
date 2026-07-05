package io.nahida.magic.command;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.api.SpellRegistry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class MagicCommand implements CommandExecutor {
    private final MagicPlugin plugin;
    public MagicCommand(MagicPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§d✦ Magic3 §7- §b" + SpellRegistry.get().size() + " 个法术");
            sender.sendMessage("§7/magic list §b列出法术");
            sender.sendMessage("§7/magic reload §b重载配置");
            return true;
        }
        if (args[0].equalsIgnoreCase("list")) {
            sender.sendMessage("§d=== 法术列表 ===");
            for (Spell s : SpellRegistry.get().all()) {
                sender.sendMessage("§7Lv" + s.level() + " §b" + s.id() + " §7- §f" + s.displayName()
                    + " §7| 蓝:" + (int) s.baseCost() + " 伤:" + s.baseDamage()
                    + " 蓄:" + s.usageTicks() + " CD:" + s.cooldownTicks());
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§a✦ 配置已重载");
            return true;
        }
        return false;
    }
}
