package io.nahida.magic.command;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.wand.MagicWand;
import io.nahida.magic.wand.WandLevel;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class WandCommand implements CommandExecutor {
    private final MagicPlugin plugin;
    public WandCommand(MagicPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§7/wand <player> <wood|iron|gold|diamond|netherite>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) { sender.sendMessage("§c玩家不在线"); return true; }
        WandLevel level = WandLevel.byName(args[1]);
        target.getInventory().addItem(MagicWand.create(level));
        sender.sendMessage("§a✦ 给 " + target.getName() + " 发放 " + level.display);
        target.sendMessage("§d✦ 你获得了 " + level.display);
        return true;
    }
}
