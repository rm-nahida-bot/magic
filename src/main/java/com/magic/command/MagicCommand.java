package com.magic.command;

import com.magic.Magic;
import com.magic.wand.WandListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class MagicCommand implements CommandExecutor, TabCompleter {

    private final Magic plugin;

    public MagicCommand(Magic plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("只有玩家可以使用此指令");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand" -> {
                if (!player.isOp()) {
                    player.sendMessage(ChatColor.RED + "需要 OP 权限");
                    return true;
                }
                Player target = args.length >= 2 ? Bukkit.getPlayer(args[1]) : player;
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "玩家不在线");
                    return true;
                }
                target.getInventory().addItem(WandListener.createWand());
                player.sendMessage(ChatColor.LIGHT_PURPLE + "✦ 已给予 " + target.getName() + " 一根 Magic Wand");
                target.sendMessage(ChatColor.LIGHT_PURPLE + "✦ 你获得了一根 Magic Wand");
            }
            case "list" -> {
                sendList(player);
            }
            case "give" -> {
                if (!player.isOp()) {
                    player.sendMessage(ChatColor.RED + "需要 OP 权限");
                    return true;
                }
                if (args.length < 3) {
                    player.sendMessage(ChatColor.RED + "用法: /magic give <玩家> <魔法ID>");
                    return true;
                }
                Player t = Bukkit.getPlayer(args[1]);
                String spellId = args[2].toLowerCase();
                if (t == null) {
                    player.sendMessage(ChatColor.RED + "玩家不在线");
                    return true;
                }
                var spell = plugin.getSpellManager().get(spellId);
                if (spell == null) {
                    player.sendMessage(ChatColor.RED + "未知魔法: " + spellId);
                    return true;
                }
                // 强制设置玩家的魔法杖当前选中
                var inv = t.getInventory();
                for (int i = 0; i < inv.getSize(); i++) {
                    var item = inv.getItem(i);
                    if (WandListener.isWand(item)) {
                        WandListener.setSelectedSpell(item, spellId);
                        inv.setItem(i, item);
                        player.sendMessage(ChatColor.LIGHT_PURPLE + "✦ 已设置 " + t.getName() + " 的当前魔法为 " + spell.getDisplayName());
                        t.sendMessage(ChatColor.LIGHT_PURPLE + "✦ 你的当前魔法被设置为 " + spell.getDisplayName());
                        return true;
                    }
                }
                player.sendMessage(ChatColor.RED + t.getName() + " 没有 Magic Wand");
            }
            default -> sendHelp(player);
        }
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.LIGHT_PURPLE + "━━━━ Magic 指令 ━━━━");
        player.sendMessage(ChatColor.GRAY + "/magic wand [玩家] " + ChatColor.WHITE + "- 发放魔法杖");
        player.sendMessage(ChatColor.GRAY + "/magic list          " + ChatColor.WHITE + "- 查看所有魔法");
        player.sendMessage(ChatColor.GRAY + "/magic give <玩家> <魔法> " + ChatColor.WHITE + "- 设置玩家当前魔法");
        player.sendMessage(ChatColor.LIGHT_PURPLE + "━━━━━━━━━━━━━━━━━━");
        player.sendMessage(ChatColor.GRAY + "持杖 Shift + 滚轮切换 | 右键释放");
    }

    private void sendList(Player player) {
        // 统计已启用的魔法数量
        long count = plugin.getSpellManager().all().values().stream()
            .filter(s -> s.isEnabled()).count();
        player.sendMessage(ChatColor.LIGHT_PURPLE + "━━━━ " + count + " 种魔法 ━━━━");
        plugin.getSpellManager().all().forEach((id, spell) -> {
            if (!spell.isEnabled()) return;
            String color = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("spell-colors." + id, "&f"));
            String tag = spell.requireOp() ? ChatColor.RED + " [OP]" : "";
            player.sendMessage(color + " " + spell.getDisplayName() + tag);
        });
        player.sendMessage(ChatColor.LIGHT_PURPLE + "━━━━━━━━━━━━━━━━");
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String alias, @NotNull String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            list.add("wand"); list.add("list"); list.add("give");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            list.addAll(plugin.getSpellManager().all().keySet());
        }
        return list;
    }
}