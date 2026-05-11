package com.manhuntlucky.commands;

import com.manhuntlucky.ManhuntLucky;
import com.manhuntlucky.manhunt.GameManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ManhuntCommand implements CommandExecutor {

    private final ManhuntLucky plugin;

    public ManhuntCommand(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        GameManager gm = plugin.getGameManager();

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("start")) {
            gm.startGame(sender);

        } else if (sub.equals("stop")) {
            gm.stopGame(sender);
            sender.sendMessage(Component.text("Game stopped.", NamedTextColor.RED));

        } else if (sub.equals("reset")) {
            gm.resetGame(sender);

        } else if (sub.equals("addrunner")) {
            if (args.length < 2) {
                sender.sendMessage(Component.text("Usage: /manhunt addrunner <player>", NamedTextColor.RED));
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
                return true;
            }
            gm.addRunner(target);
            sender.sendMessage(Component.text(target.getName() + " is now a runner.", NamedTextColor.GREEN));

        } else if (sub.equals("addhunter")) {
            if (args.length < 2) {
                sender.sendMessage(Component.text("Usage: /manhunt addhunter <player>", NamedTextColor.RED));
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
                return true;
            }
            gm.addHunter(target);
            sender.sendMessage(Component.text(target.getName() + " is now a hunter.", NamedTextColor.RED));

        } else if (sub.equals("status")) {
            sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━", NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("Game State: " + gm.getState(), NamedTextColor.WHITE));
            StringBuilder runners = new StringBuilder();
            for (java.util.UUID uuid : gm.getRunners()) {
                Player p = Bukkit.getPlayer(uuid);
                runners.append(p != null ? p.getName() : uuid.toString().substring(0, 8)).append(" ");
            }
            StringBuilder hunters = new StringBuilder();
            for (java.util.UUID uuid : gm.getHunters()) {
                Player p = Bukkit.getPlayer(uuid);
                hunters.append(p != null ? p.getName() : uuid.toString().substring(0, 8)).append(" ");
            }
            sender.sendMessage(Component.text("Runners: " + (runners.length() == 0 ? "none" : runners.toString().trim()), NamedTextColor.GREEN));
            sender.sendMessage(Component.text("Hunters: " + (hunters.length() == 0 ? "none" : hunters.toString().trim()), NamedTextColor.RED));
            sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━", NamedTextColor.YELLOW));

        } else {
            sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("━━━ ManhuntLucky Commands ━━━", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/manhunt addrunner <player>", NamedTextColor.AQUA).append(Component.text(" — Set a runner", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/manhunt addhunter <player>", NamedTextColor.AQUA).append(Component.text(" — Set a hunter", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/manhunt start", NamedTextColor.AQUA).append(Component.text(" — Start the game", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/manhunt stop", NamedTextColor.AQUA).append(Component.text(" — Stop the game", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/manhunt reset", NamedTextColor.AQUA).append(Component.text(" — Reset everything", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/manhunt status", NamedTextColor.AQUA).append(Component.text(" — Show current roles", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/luckygive <player> <normal|rare|ultra> [amount]", NamedTextColor.AQUA));
    }
}
