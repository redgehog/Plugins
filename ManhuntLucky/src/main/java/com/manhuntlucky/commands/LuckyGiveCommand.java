package com.manhuntlucky.commands;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.lucky.LuckyBlockManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class LuckyGiveCommand implements CommandExecutor {

    private final ManhuntLucky plugin;

    public LuckyGiveCommand(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /luckygive <player> <normal|rare|ultra> [amount]", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player '" + args[0] + "' not found.", NamedTextColor.RED));
            return true;
        }

        LuckyBlockManager.Tier tier;
        try {
            tier = LuckyBlockManager.Tier.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Component.text("Invalid tier. Use: normal, rare, or ultra", NamedTextColor.RED));
            return true;
        }

        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.min(64, Math.max(1, Integer.parseInt(args[2])));
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid amount. Using 1.", NamedTextColor.YELLOW));
            }
        }

        ItemStack luckyBlock = plugin.getLuckyBlockManager().createLuckyBlockItem(tier, amount);
        target.getInventory().addItem(luckyBlock);

        String tierName = tier.name().charAt(0) + tier.name().substring(1).toLowerCase();
        sender.sendMessage(Component.text("Gave " + amount + "x " + tierName + " Lucky Block to " + target.getName(), NamedTextColor.GREEN));
        target.sendMessage(Component.text("You received " + amount + "x " + tierName + " Lucky Block!", NamedTextColor.YELLOW));

        return true;
    }
}
