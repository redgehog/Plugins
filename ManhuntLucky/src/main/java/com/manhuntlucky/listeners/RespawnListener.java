package com.manhuntlucky.listeners;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.manhunt.GameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

public class RespawnListener implements Listener {

    private final ManhuntLucky plugin;

    public RespawnListener(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        GameManager gm = plugin.getGameManager();

        if (gm.getState() != GameManager.GameState.RUNNING) return;
        if (!gm.isHunter(player)) return;

        // Give compass back 1 tick after respawn so inventory is ready
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!gm.hasCompass(player)) {
                gm.giveCompass(player);
            }
        }, 1L);
    }
}
