package com.manhuntlucky;

import com.manhuntlucky.commands.LuckyGiveCommand;
import com.manhuntlucky.commands.ManhuntCommand;
import com.manhuntlucky.listeners.CompassListener;
import com.manhuntlucky.listeners.DeathListener;
import com.manhuntlucky.listeners.LuckyBlockListener;
import com.manhuntlucky.listeners.RespawnListener;
import com.manhuntlucky.lucky.LuckyBlockManager;
import com.manhuntlucky.manhunt.GameManager;
import org.bukkit.plugin.java.JavaPlugin;

public class ManhuntLucky extends JavaPlugin {

    private static ManhuntLucky instance;
    private GameManager gameManager;
    private LuckyBlockManager luckyBlockManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        gameManager = new GameManager(this);
        luckyBlockManager = new LuckyBlockManager(this);

        // Register listeners
        getServer().getPluginManager().registerEvents(new LuckyBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new CompassListener(this), this);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new RespawnListener(this), this);

        // Register commands
        getCommand("manhunt").setExecutor(new ManhuntCommand(this));
        getCommand("luckygive").setExecutor(new LuckyGiveCommand(this));

        getLogger().info("ManhuntLucky enabled!");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) gameManager.stopGame(null);
        getLogger().info("ManhuntLucky disabled.");
    }

    public static ManhuntLucky getInstance() {
        return instance;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public LuckyBlockManager getLuckyBlockManager() {
        return luckyBlockManager;
    }
}
