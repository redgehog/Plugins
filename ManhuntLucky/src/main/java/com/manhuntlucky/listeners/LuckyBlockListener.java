package com.manhuntlucky.listeners;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.lucky.LuckyBlockManager;
import com.manhuntlucky.lucky.LuckyBlockManager.Tier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;

public class LuckyBlockListener implements Listener {

    private final ManhuntLucky plugin;
    // Track placed lucky block locations so we don't trigger on naturally generated blocks
    private final Set<Location> placedLuckyBlocks = new HashSet<>();

    public LuckyBlockListener(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (!isLuckyBlockItem(item)) return;

        // Register this location as a lucky block
        placedLuckyBlocks.add(event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Location loc = block.getLocation();

        if (!placedLuckyBlocks.contains(loc)) return;

        // It's a lucky block!
        placedLuckyBlocks.remove(loc);
        event.setDropItems(false); // No vanilla drops

        Player player = event.getPlayer();
        LuckyBlockManager manager = plugin.getLuckyBlockManager();
        Tier tier = manager.getTierFromMaterial(block.getType());

        if (tier == null) return;

        // Announce in chat
        String tierDisplay = switch (tier) {
            case NORMAL -> "§e§lLucky Block";
            case RARE   -> "§b§lRare Lucky Block";
            case ULTRA  -> "§d§lUltra Lucky Block";
        };
        player.sendMessage(Component.text("You broke a " + tierDisplay + "§r§7 — triggering event...", NamedTextColor.GRAY));

        // Trigger the event (slightly delayed so block removal is clean)
        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                manager.triggerEvent(player, loc.clone().add(0.5, 0.5, 0.5), tier), 1L);
    }

    private boolean isLuckyBlockItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        var meta = item.getItemMeta();
        if (!meta.hasDisplayName()) return false;
        String name = PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        return name.contains("Lucky Block");
    }
}
