package com.manhuntlucky.listeners;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.manhunt.GameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;

public class DeathListener implements Listener {

    private final ManhuntLucky plugin;

    public DeathListener(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        GameManager gm = plugin.getGameManager();

        if (gm.getState() != GameManager.GameState.RUNNING) return;

        // --- Compass protection: remove compass from drop list for hunters ---
        if (gm.isHunter(player)) {
            Iterator<ItemStack> iter = event.getDrops().iterator();
            while (iter.hasNext()) {
                ItemStack drop = iter.next();
                if (gm.isHunterCompass(drop)) {
                    iter.remove();
                }
            }
            // Keep compass in inventory (it won't drop, respawn restores it)
            // We schedule giving it back on respawn via RespawnListener below
        }

        // --- Runner death: check win condition ---
        if (gm.isRunner(player)) {
            // Schedule check after death is processed (so player is actually dead)
            plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                    gm.checkRunnerDeath(player), 1L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEnderDragonDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.EnderDragon)) return;
        GameManager gm = plugin.getGameManager();
        if (gm.getState() != GameManager.GameState.RUNNING) return;

        // Find the runner who killed the dragon (or just any online runner)
        Player killer = event.getEntity().getKiller();
        if (killer != null && gm.isRunner(killer)) {
            gm.checkEnderDragonKill(killer);
        } else {
            // Even if we can't confirm who killed it, runners win if dragon is dead
            for (java.util.UUID uuid : gm.getRunners()) {
                Player runner = plugin.getServer().getPlayer(uuid);
                if (runner != null && runner.isOnline()) {
                    gm.checkEnderDragonKill(runner);
                    break;
                }
            }
        }
    }
}
