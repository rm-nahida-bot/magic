package io.nahida.magic.listener;

import io.nahida.magic.MagicPlugin;
import io.nahida.magic.api.Spell;
import io.nahida.magic.mana.ManaManager;
import io.nahida.magic.wand.MagicWand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 法杖右键释放 + 蓄力
 */
public class WandUseListener implements Listener {
    private final MagicPlugin plugin;
    private final ManaManager mana;
    private final Map<UUID, ChargeState> charging = new HashMap<>();

    public WandUseListener(MagicPlugin plugin, ManaManager mana) {
        this.plugin = plugin;
        this.mana = mana;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        ItemStack hand = e.getItem();
        if (hand == null || !MagicWand.isMagicWand(hand)) return;
        Action action = e.getAction();
        Spell spell = MagicWand.getSelectedSpell(hand);
        if (spell == null) {
            p.sendMessage("§c法杖未装入法术");
            return;
        }
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            UUID uid = p.getUniqueId();
            // 蓄力检测
            if (!charging.containsKey(uid)) {
                if (mana.getMana(p) < spell.baseCost()) {
                    p.sendMessage("§c法力不足 (" + (int) spell.baseCost() + ")");
                    return;
                }
                charging.put(uid, new ChargeState(spell, System.currentTimeMillis()));
                p.sendMessage("§d✦ 蓄力 " + spell.displayName() + " §7(松开右键释放)");
            } else {
                // 释放
                ChargeState st = charging.remove(uid);
                long cost = System.currentTimeMillis() - st.start;
                if (cost < spell.usageTicks() * 50L) {
                    p.sendMessage("§c蓄力未完成");
                    return;
                }
                spell.cast(p, action);
            }
        }
    }

    private record ChargeState(Spell spell, long start) {}
}
