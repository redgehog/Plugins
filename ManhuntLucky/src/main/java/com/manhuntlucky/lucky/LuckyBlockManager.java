package com.manhuntlucky.lucky;

import com.manhuntlucky.ManhuntLucky;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class LuckyBlockManager {

    public enum Tier { NORMAL, RARE, ULTRA }

    private final ManhuntLucky plugin;
    private final Random random = new Random();

    // Block types for each tier (from config)
    private final Material normalBlock;
    private final Material rareBlock;
    private final Material ultraBlock;

    public LuckyBlockManager(ManhuntLucky plugin) {
        this.plugin = plugin;
        normalBlock = Material.valueOf(plugin.getConfig().getString("lucky-blocks.normal-block", "SPONGE"));
        rareBlock   = Material.valueOf(plugin.getConfig().getString("lucky-blocks.rare-block",   "GLOWSTONE"));
        ultraBlock  = Material.valueOf(plugin.getConfig().getString("lucky-blocks.ultra-block",  "SEA_LANTERN"));
    }

    public Material getMaterial(Tier tier) {
        return switch (tier) {
            case NORMAL -> normalBlock;
            case RARE   -> rareBlock;
            case ULTRA  -> ultraBlock;
        };
    }

    public Tier getTierFromMaterial(Material mat) {
        if (mat == normalBlock) return Tier.NORMAL;
        if (mat == rareBlock)   return Tier.RARE;
        if (mat == ultraBlock)  return Tier.ULTRA;
        return null;
    }

    // -------------------------------------------------------------------------
    // Item stacks for giving lucky blocks
    // -------------------------------------------------------------------------

    public ItemStack createLuckyBlockItem(Tier tier, int amount) {
        ItemStack item = new ItemStack(getMaterial(tier), amount);
        var meta = item.getItemMeta();

        Component name = switch (tier) {
            case NORMAL -> Component.text("✦ Lucky Block", NamedTextColor.YELLOW, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
            case RARE   -> Component.text("✦ Rare Lucky Block", NamedTextColor.AQUA, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
            case ULTRA  -> Component.text("✦ Ultra Lucky Block", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
        };

        String tierLabel = switch (tier) {
            case NORMAL -> "§eTier: Normal";
            case RARE   -> "§bTier: Rare";
            case ULTRA  -> "§dTier: Ultra";
        };

        meta.displayName(name);
        meta.lore(List.of(
                Component.text(tierLabel).decoration(TextDecoration.ITALIC, false),
                Component.text("Break to trigger a random event!", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        item.setItemMeta(meta);
        return item;
    }

    // -------------------------------------------------------------------------
    // Trigger events
    // -------------------------------------------------------------------------

    public void triggerEvent(Player player, Location loc, Tier tier) {
        // Pick a random event based on tier
        int roll = random.nextInt(100);
        switch (tier) {
            case NORMAL -> triggerNormal(player, loc, roll);
            case RARE   -> triggerRare(player, loc, roll);
            case ULTRA  -> triggerUltra(player, loc, roll);
        }
    }

    // ----- NORMAL TIER (0-99) -----
    private void triggerNormal(Player player, Location loc, int roll) {
        if (roll < 20) {
            eventRandomItems(player, loc, false);
        } else if (roll < 35) {
            eventSmallExplosion(player, loc);
        } else if (roll < 50) {
            eventSpawnMobs(player, loc, Tier.NORMAL);
        } else if (roll < 65) {
            eventRandomPotion(player, Tier.NORMAL);
        } else if (roll < 80) {
            eventSmallLootDrop(player, loc);
        } else if (roll < 90) {
            eventLightningStrike(player, loc, false);
        } else {
            eventRandomItems(player, loc, false);
        }
    }

    // ----- RARE TIER (0-99) -----
    private void triggerRare(Player player, Location loc, int roll) {
        if (roll < 20) {
            eventRandomItems(player, loc, true);
        } else if (roll < 35) {
            eventMediumExplosion(player, loc);
        } else if (roll < 50) {
            eventSpawnMobs(player, loc, Tier.RARE);
        } else if (roll < 65) {
            eventRandomPotion(player, Tier.RARE);
        } else if (roll < 75) {
            eventAirdrop(player, loc, Tier.RARE);
        } else if (roll < 85) {
            eventLightningStrike(player, loc, true);
        } else if (roll < 93) {
            eventRandomEnchantedGear(player, false);
        } else {
            eventMobCircle(player, loc, Tier.RARE);
        }
    }

    // ----- ULTRA TIER (0-99) -----
    private void triggerUltra(Player player, Location loc, int roll) {
        if (roll < 15) {
            eventRandomItems(player, loc, true);
            eventRandomPotion(player, Tier.ULTRA);
        } else if (roll < 25) {
            eventBigExplosion(player, loc);
        } else if (roll < 40) {
            eventSpawnMobs(player, loc, Tier.ULTRA);
        } else if (roll < 55) {
            eventAirdrop(player, loc, Tier.ULTRA);
        } else if (roll < 65) {
            eventRandomEnchantedGear(player, true);
        } else if (roll < 75) {
            eventMultipleEffects(player);
        } else if (roll < 85) {
            eventMobCircle(player, loc, Tier.ULTRA);
        } else if (roll < 93) {
            eventRareItems(player);
        } else {
            // Extra lucky: airdrop + gear + effects
            eventAirdrop(player, loc, Tier.ULTRA);
            eventRandomEnchantedGear(player, true);
            eventMultipleEffects(player);
            announce(player, "§d§l✦ JACKPOT! ✦", "§dYou hit the ultra jackpot!");
        }
    }

    // -------------------------------------------------------------------------
    // Individual events
    // -------------------------------------------------------------------------

    /** Drop random vanilla items, quantity 1-8 (normal) or 1-16 (rare+) */
    private void eventRandomItems(Player player, Location loc, boolean better) {
        Material[] pool = better ? RARE_ITEM_POOL : NORMAL_ITEM_POOL;
        int count = random.nextInt(3) + 2; // 2-4 different item types
        announce(player, "§e✦ Random Items!", "§7Some items have appeared...");
        for (int i = 0; i < count; i++) {
            Material mat = pool[random.nextInt(pool.length)];
            int qty = 1 + random.nextInt(better ? 12 : 6);
            loc.getWorld().dropItemNaturally(loc, new ItemStack(mat, qty));
        }
    }

    /** Drop rare/special items */
    private void eventRareItems(Player player) {
        announce(player, "§d✦ Rare Treasure!", "§dSome extremely rare items have appeared!");
        Material[] rares = {
            Material.NETHERITE_INGOT, Material.ELYTRA, Material.TOTEM_OF_UNDYING,
            Material.ENCHANTED_GOLDEN_APPLE, Material.DRAGON_EGG, Material.NETHER_STAR
        };
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            Material mat = rares[random.nextInt(rares.length)];
            player.getLocation().getWorld().dropItemNaturally(player.getLocation(), new ItemStack(mat, 1));
        }
    }

    /** Small explosion — won't kill the player (safe explosion) */
    private void eventSmallExplosion(Player player, Location loc) {
        announce(player, "§c✦ Mini Explosion!", "§7Oops...");
        loc.getWorld().createExplosion(loc, 1.5f, false, false);
        loc.getWorld().playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.2f);
    }

    private void eventMediumExplosion(Player player, Location loc) {
        announce(player, "§c✦ Explosion!", "§7BOOM!");
        loc.getWorld().createExplosion(loc, 3.0f, false, false);
    }

    private void eventBigExplosion(Player player, Location loc) {
        announce(player, "§4✦ MASSIVE EXPLOSION!", "§cRUN!!!");
        // Delay slightly so player can react
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= 3) {
                    loc.getWorld().createExplosion(loc, 5.5f, false, false);
                    cancel();
                }
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, (float)(0.5 + ticks * 0.3));
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 10L);
    }

    /** Lightning strike — cosmetic (no damage) or real */
    private void eventLightningStrike(Player player, Location loc, boolean damage) {
        announce(player, "§e✦ Lightning Strike!", "§eBOLT FROM THE SKY!");
        if (damage) {
            loc.getWorld().strikeLightning(loc);
        } else {
            loc.getWorld().strikeLightningEffect(loc);
        }
    }

    /** Spawn mobs based on tier */
    private void eventSpawnMobs(Player player, Location loc, Tier tier) {
        List<EntityType> pool = switch (tier) {
            case NORMAL -> List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER);
            case RARE   -> List.of(EntityType.CAVE_SPIDER, EntityType.WITCH, EntityType.PILLAGER, EntityType.HUSK, EntityType.STRAY);
            case ULTRA  -> List.of(EntityType.WITHER_SKELETON, EntityType.ELDER_GUARDIAN, EntityType.EVOKER, EntityType.RAVAGER);
        };
        int count = switch (tier) {
            case NORMAL -> 2 + random.nextInt(3);  // 2-4
            case RARE   -> 3 + random.nextInt(3);  // 3-5
            case ULTRA  -> 1 + random.nextInt(3);  // 1-2 (they're strong)
        };

        EntityType chosen = pool.get(random.nextInt(pool.size()));
        announce(player, "§c✦ Mob Spawn!", "§7Watch out for " + count + "x " + formatName(chosen.name()) + "!");

        for (int i = 0; i < count; i++) {
            double angle = (2 * Math.PI / count) * i;
            double x = loc.getX() + Math.cos(angle) * 2;
            double z = loc.getZ() + Math.sin(angle) * 2;
            Location spawnLoc = new Location(loc.getWorld(), x, loc.getY(), z);
            loc.getWorld().spawnEntity(spawnLoc, chosen);
        }
    }

    /** Circle of mobs around player */
    private void eventMobCircle(Player player, Location loc, Tier tier) {
        List<EntityType> pool = tier == Tier.ULTRA
                ? List.of(EntityType.WITHER_SKELETON, EntityType.EVOKER, EntityType.WITCH)
                : List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER);
        int count = tier == Tier.ULTRA ? 4 : 6;
        announce(player, "§c✦ You're Surrounded!", "§cA ring of monsters appears!");

        EntityType chosen = pool.get(random.nextInt(pool.size()));
        for (int i = 0; i < count; i++) {
            double angle = (2 * Math.PI / count) * i;
            double x = loc.getX() + Math.cos(angle) * 3;
            double z = loc.getZ() + Math.sin(angle) * 3;
            loc.getWorld().spawnEntity(new Location(loc.getWorld(), x, loc.getY(), z), chosen);
        }
    }

    /** Random potion effects */
    private void eventRandomPotion(Player player, Tier tier) {
        PotionEffectType[] good = {
            PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.REGENERATION,
            PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.JUMP_BOOST,
            PotionEffectType.NIGHT_VISION, PotionEffectType.SATURATION
        };
        PotionEffectType[] bad = {
            PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS, PotionEffectType.POISON,
            PotionEffectType.BLINDNESS, PotionEffectType.HUNGER, PotionEffectType.NAUSEA
        };

        boolean isGood = random.nextBoolean();
        PotionEffectType[] pool = isGood ? good : bad;
        PotionEffectType chosen = pool[random.nextInt(pool.length)];

        int durationTicks = switch (tier) {
            case NORMAL -> 20 * 30;   // 30 seconds
            case RARE   -> 20 * 60;   // 60 seconds
            case ULTRA  -> 20 * 120;  // 2 minutes
        };
        int amplifier = switch (tier) {
            case NORMAL -> 0;
            case RARE   -> 1;
            case ULTRA  -> 2;
        };

        player.addPotionEffect(new PotionEffect(chosen, durationTicks, amplifier));
        String color = isGood ? "§a" : "§c";
        announce(player, color + "✦ Potion Effect!",
                color + formatName(chosen.getName()) + " " + (amplifier + 1) + " for " + (durationTicks / 20) + "s");
    }

    /** Multiple random effects at once (Ultra) */
    private void eventMultipleEffects(Player player) {
        announce(player, "§d✦ Potion Overload!", "§dYou're soaked in magic!");
        PotionEffectType[] effects = {
            PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.REGENERATION,
            PotionEffectType.RESISTANCE, PotionEffectType.JUMP_BOOST
        };
        for (PotionEffectType eff : effects) {
            player.addPotionEffect(new PotionEffect(eff, 20 * 60, 1));
        }
    }

    /** Drop a loot chest at the player's location */
    private void eventSmallLootDrop(Player player, Location loc) {
        announce(player, "§a✦ Loot Drop!", "§7Some goodies have appeared!");
        Material[] loot = {Material.IRON_INGOT, Material.GOLD_INGOT, Material.BREAD, Material.ARROW,
                Material.COOKED_BEEF, Material.LEATHER_CHESTPLATE, Material.IRON_SWORD};
        int count = 2 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            loc.getWorld().dropItemNaturally(loc, new ItemStack(loot[random.nextInt(loot.length)], 1 + random.nextInt(8)));
        }
    }

    /** Airdrop: spawns a falling chest of loot that lands nearby */
    private void eventAirdrop(Player player, Location loc, Tier tier) {
        announce(player, "§b✦ AIRDROP!", "§bLook up! Supplies incoming!");

        // Spawn items above and let them fall
        Location dropLoc = loc.clone().add(
                (random.nextDouble() - 0.5) * 10,
                30,
                (random.nextDouble() - 0.5) * 10
        );

        Material[] lootPool = tier == Tier.ULTRA ? ULTRA_AIRDROP_POOL : RARE_AIRDROP_POOL;
        int count = tier == Tier.ULTRA ? 6 + random.nextInt(5) : 4 + random.nextInt(4);

        // Delay to give "falling" feeling
        new BukkitRunnable() {
            @Override
            public void run() {
                for (int i = 0; i < count; i++) {
                    Material mat = lootPool[random.nextInt(lootPool.length)];
                    int qty = 1 + random.nextInt(tier == Tier.ULTRA ? 8 : 4);
                    Item dropped = (Item) dropLoc.getWorld().dropItemNaturally(dropLoc, new ItemStack(mat, qty));
                }
                dropLoc.getWorld().playSound(dropLoc, Sound.ENTITY_ITEM_PICKUP, 1f, 0.5f);
                dropLoc.getWorld().spawnParticle(Particle.EXPLOSION, dropLoc, 5);
            }
        }.runTaskLater(plugin, 40L); // 2 second delay
    }

    /** Give enchanted gear */
    private void eventRandomEnchantedGear(Player player, boolean ultra) {
        announce(player, "§6✦ Enchanted Gear!", ultra ? "§6Legendary equipment!" : "§6Some enchanted gear!");

        Material[] weapons = ultra
                ? new Material[]{Material.DIAMOND_SWORD, Material.DIAMOND_AXE, Material.TRIDENT}
                : new Material[]{Material.IRON_SWORD, Material.IRON_AXE, Material.BOW};
        Material[] armor = ultra
                ? new Material[]{Material.DIAMOND_CHESTPLATE, Material.DIAMOND_HELMET, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS}
                : new Material[]{Material.IRON_CHESTPLATE, Material.IRON_HELMET, Material.IRON_LEGGINGS, Material.IRON_BOOTS};

        // Give 1 weapon + 1 armor piece
        ItemStack weapon = new ItemStack(weapons[random.nextInt(weapons.length)]);
        ItemStack armor1 = new ItemStack(armor[random.nextInt(armor.length)]);

        if (ultra) {
            enchant(weapon, org.bukkit.enchantments.Enchantment.SHARPNESS, 4);
            enchant(weapon, org.bukkit.enchantments.Enchantment.UNBREAKING, 3);
            enchant(armor1, org.bukkit.enchantments.Enchantment.PROTECTION, 4);
            enchant(armor1, org.bukkit.enchantments.Enchantment.UNBREAKING, 3);
        } else {
            enchant(weapon, org.bukkit.enchantments.Enchantment.SHARPNESS, 2);
            enchant(armor1, org.bukkit.enchantments.Enchantment.PROTECTION, 2);
        }

        player.getInventory().addItem(weapon);
        player.getInventory().addItem(armor1);
    }

    // -------------------------------------------------------------------------
    // Item pools
    // -------------------------------------------------------------------------

    private static final Material[] NORMAL_ITEM_POOL = {
        Material.BREAD, Material.APPLE, Material.COOKED_BEEF, Material.COOKED_CHICKEN,
        Material.IRON_INGOT, Material.GOLD_INGOT, Material.COAL, Material.FLINT,
        Material.ARROW, Material.TORCH, Material.STRING, Material.FEATHER,
        Material.GRAVEL, Material.SAND, Material.OAK_LOG, Material.COBBLESTONE,
        Material.WOODEN_SWORD, Material.LEATHER_BOOTS, Material.FISHING_ROD,
        Material.WATER_BUCKET, Material.MILK_BUCKET, Material.TNT
    };

    private static final Material[] RARE_ITEM_POOL = {
        Material.DIAMOND, Material.EMERALD, Material.GOLD_INGOT, Material.IRON_INGOT,
        Material.COOKED_BEEF, Material.ENCHANTED_GOLDEN_APPLE, Material.GOLDEN_APPLE,
        Material.ENDER_PEARL, Material.BLAZE_ROD, Material.GHAST_TEAR,
        Material.IRON_CHESTPLATE, Material.IRON_SWORD, Material.BOW,
        Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.EXPERIENCE_BOTTLE,
        Material.LAPIS_LAZULI, Material.REDSTONE
    };

    private static final Material[] RARE_AIRDROP_POOL = {
        Material.DIAMOND, Material.IRON_INGOT, Material.GOLD_INGOT, Material.COOKED_BEEF,
        Material.GOLDEN_APPLE, Material.ENDER_PEARL, Material.ARROW, Material.BOW,
        Material.IRON_SWORD, Material.IRON_CHESTPLATE, Material.SHIELD
    };

    private static final Material[] ULTRA_AIRDROP_POOL = {
        Material.NETHERITE_INGOT, Material.DIAMOND, Material.DIAMOND_SWORD, Material.DIAMOND_CHESTPLATE,
        Material.ENCHANTED_GOLDEN_APPLE, Material.TOTEM_OF_UNDYING, Material.ENDER_PEARL,
        Material.BLAZE_ROD, Material.GHAST_TEAR, Material.ELYTRA, Material.SHULKER_BOX
    };

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    private void enchant(ItemStack item, org.bukkit.enchantments.Enchantment ench, int level) {
        item.addUnsafeEnchantment(ench, level);
    }

    private void announce(Player player, String title, String subtitle) {
        player.sendTitle(title, subtitle, 5, 40, 10);
        player.sendMessage(Component.text(ChatColor.translateAlternateColorCodes('§', title + " " + subtitle)));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.0f);
    }

    private String formatName(String name) {
        String[] words = name.toLowerCase().split("[_\\s]+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}
