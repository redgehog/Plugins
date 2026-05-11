package com.manhuntlucky.manhunt;

import com.manhuntlucky.ManhuntLucky;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;

import java.util.*;

public class GameManager {

    private final ManhuntLucky plugin;

    public enum GameState { IDLE, RUNNING }

    private GameState state = GameState.IDLE;
    private final Set<UUID> runners = new HashSet<>();
    private final Set<UUID> hunters = new HashSet<>();

    public GameManager(ManhuntLucky plugin) {
        this.plugin = plugin;
    }

    // -------------------------------------------------------------------------
    // Role management (pre-game)
    // -------------------------------------------------------------------------

    public void addRunner(Player player) {
        hunters.remove(player.getUniqueId());
        runners.add(player.getUniqueId());
        player.sendMessage(Component.text("You are now a ", NamedTextColor.GRAY)
                .append(Component.text("Runner", NamedTextColor.GREEN, TextDecoration.BOLD)));
    }

    public void addHunter(Player player) {
        runners.remove(player.getUniqueId());
        hunters.add(player.getUniqueId());
        player.sendMessage(Component.text("You are now a ", NamedTextColor.GRAY)
                .append(Component.text("Hunter", NamedTextColor.RED, TextDecoration.BOLD)));
    }

    public boolean isRunner(Player player) {
        return runners.contains(player.getUniqueId());
    }

    public boolean isHunter(Player player) {
        return hunters.contains(player.getUniqueId());
    }

    // -------------------------------------------------------------------------
    // Game lifecycle
    // -------------------------------------------------------------------------

    public boolean startGame(CommandSender sender) {
        if (state == GameState.RUNNING) {
            sender.sendMessage(Component.text("A game is already running!", NamedTextColor.RED));
            return false;
        }
        if (runners.isEmpty()) {
            sender.sendMessage(Component.text("You need at least one runner! Use /manhunt addrunner <player>", NamedTextColor.RED));
            return false;
        }
        if (hunters.isEmpty()) {
            sender.sendMessage(Component.text("You need at least one hunter! Use /manhunt addhunter <player>", NamedTextColor.RED));
            return false;
        }

        state = GameState.RUNNING;

        // Give hunters their compasses
        for (UUID uuid : hunters) {
            Player hunter = Bukkit.getPlayer(uuid);
            if (hunter != null && hunter.isOnline()) {
                giveCompass(hunter);
            }
        }

        // Broadcast start
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.YELLOW));
        Bukkit.broadcast(Component.text("  MANHUNT  ", NamedTextColor.GOLD, TextDecoration.BOLD));
        Bukkit.broadcast(Component.text("  The hunt has begun!", NamedTextColor.WHITE));
        listRoles();
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.YELLOW));

        // Play sounds
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }

        return true;
    }

    public void stopGame(CommandSender sender) {
        if (state == GameState.IDLE) return;
        state = GameState.IDLE;

        // Remove compasses from hunters
        for (UUID uuid : hunters) {
            Player hunter = Bukkit.getPlayer(uuid);
            if (hunter != null) removeCompass(hunter);
        }

        runners.clear();
        hunters.clear();

        Bukkit.broadcast(Component.text("The manhunt has ended.", NamedTextColor.RED, TextDecoration.BOLD));
    }

    public void resetGame(CommandSender sender) {
        stopGame(sender);
        sender.sendMessage(Component.text("Game reset. Assign roles and use /manhunt start.", NamedTextColor.GREEN));
    }

    // -------------------------------------------------------------------------
    // Win conditions
    // -------------------------------------------------------------------------

    public void checkRunnerDeath(Player runner) {
        if (state != GameState.RUNNING) return;
        if (!isRunner(runner)) return;

        // Check if all runners are dead (offline = eliminated for simplicity)
        boolean allRunnersDead = runners.stream()
                .map(Bukkit::getPlayer)
                .allMatch(p -> p == null || !p.isOnline());

        if (allRunnersDead) {
            huntersWin();
        }
    }

    public void checkEnderDragonKill(Player runner) {
        if (state != GameState.RUNNING) return;
        if (!isRunner(runner)) return;
        runnersWin();
    }

    private void runnersWin() {
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GREEN));
        Bukkit.broadcast(Component.text("  RUNNERS WIN!  ", NamedTextColor.GREEN, TextDecoration.BOLD));
        Bukkit.broadcast(Component.text("  The Ender Dragon has been slain!", NamedTextColor.WHITE));
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GREEN));
        celebrateFireworks(true);
        stopGame(Bukkit.getConsoleSender());
    }

    private void huntersWin() {
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.RED));
        Bukkit.broadcast(Component.text("  HUNTERS WIN!  ", NamedTextColor.RED, TextDecoration.BOLD));
        Bukkit.broadcast(Component.text("  All runners have been eliminated!", NamedTextColor.WHITE));
        Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.RED));
        celebrateFireworks(false);
        stopGame(Bukkit.getConsoleSender());
    }

    // -------------------------------------------------------------------------
    // Compass
    // -------------------------------------------------------------------------

    public void giveCompass(Player hunter) {
        // Make sure they don't already have one
        if (hasCompass(hunter)) return;

        ItemStack compass = new ItemStack(Material.COMPASS);
        CompassMeta meta = (CompassMeta) compass.getItemMeta();
        meta.displayName(Component.text("Hunter's Compass", NamedTextColor.RED, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Right-click to track a runner", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Kept on death", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        compass.setItemMeta(meta);
        hunter.getInventory().addItem(compass);
    }

    public void updateCompass(Player hunter) {
        if (state != GameState.RUNNING) return;
        if (runners.isEmpty()) return;

        // Find nearest runner
        Player nearestRunner = null;
        double nearestDist = Double.MAX_VALUE;

        for (UUID uuid : runners) {
            Player runner = Bukkit.getPlayer(uuid);
            if (runner == null || !runner.isOnline()) continue;
            // Only track in same world
            if (!runner.getWorld().equals(hunter.getWorld())) continue;

            double dist = hunter.getLocation().distanceSquared(runner.getLocation());
            if (dist < nearestDist) {
                nearestDist = dist;
                nearestRunner = runner;
            }
        }

        if (nearestRunner == null) {
            hunter.sendMessage(Component.text("No runners found in your world.", NamedTextColor.YELLOW));
            return;
        }

        // Update lodestone compass target
        for (ItemStack item : hunter.getInventory().getContents()) {
            if (!isHunterCompass(item)) continue;
            CompassMeta meta = (CompassMeta) item.getItemMeta();
            meta.setLodestone(nearestRunner.getLocation());
            meta.setLodestoneTracked(false); // doesn't need actual lodestone block
            item.setItemMeta(meta);
        }

        hunter.sendMessage(Component.text("Tracking ", NamedTextColor.GRAY)
                .append(Component.text(nearestRunner.getName(), NamedTextColor.GREEN))
                .append(Component.text(" — " + (int) Math.sqrt(nearestDist) + " blocks away", NamedTextColor.GRAY)));

        hunter.playSound(hunter.getLocation(), Sound.ITEM_LODESTONE_COMPASS_LOCK, 0.5f, 1.2f);
    }

    public boolean hasCompass(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isHunterCompass(item)) return true;
        }
        return false;
    }

    public boolean isHunterCompass(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS) return false;
        if (!item.hasItemMeta()) return false;
        Component name = item.getItemMeta().displayName();
        if (name == null) return false;
        // Serialize and check for our marker text
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(name).equals("Hunter's Compass");
    }

    public void removeCompass(Player player) {
        player.getInventory().getContents();
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (isHunterCompass(item)) {
                player.getInventory().setItem(i, null);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void listRoles() {
        StringBuilder runnerNames = new StringBuilder();
        for (UUID uuid : runners) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) runnerNames.append(p.getName()).append(" ");
        }
        StringBuilder hunterNames = new StringBuilder();
        for (UUID uuid : hunters) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) hunterNames.append(p.getName()).append(" ");
        }
        Bukkit.broadcast(Component.text("  Runners: ", NamedTextColor.GREEN)
                .append(Component.text(runnerNames.toString().trim(), NamedTextColor.WHITE)));
        Bukkit.broadcast(Component.text("  Hunters: ", NamedTextColor.RED)
                .append(Component.text(hunterNames.toString().trim(), NamedTextColor.WHITE)));
    }

    private void celebrateFireworks(boolean runnersWon) {
        // Spawn a quick firework for each online player
        for (Player p : Bukkit.getOnlinePlayers()) {
            org.bukkit.entity.Firework fw = p.getWorld().spawn(p.getLocation(), org.bukkit.entity.Firework.class);
            org.bukkit.FireworkEffect.Builder builder = org.bukkit.FireworkEffect.builder()
                    .with(org.bukkit.FireworkEffect.Type.STAR)
                    .withColor(runnersWon ? Color.GREEN : Color.RED)
                    .withFade(Color.WHITE)
                    .withFlicker();
            try {
                org.bukkit.inventory.meta.FireworkMeta fwMeta = fw.getFireworkMeta();
                fwMeta.addEffect(builder.build());
                fwMeta.setPower(1);
                fw.setFireworkMeta(fwMeta);
            } catch (Exception ignored) {}
        }
    }

    public GameState getState() { return state; }
    public Set<UUID> getRunners() { return runners; }
    public Set<UUID> getHunters() { return hunters; }
}
