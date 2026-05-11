package com.manhuntlucky.listeners;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.manhunt.GameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class CompassListener implements Listener {

    private final ManhuntLucky plugin;

    public CompassListener(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Only main hand right-clicks
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();

        // Must be a hunter with the compass
        if (!gm.isHunter(player)) return;
        if (!gm.isHunterCompass(player.getInventory().getItemInMainHand())) return;

        // Update compass
        gm.updateCompass(player);
        event.setCancelled(true);
    }
}
