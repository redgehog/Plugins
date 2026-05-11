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
        if (tier == Tier.RARE) return rareBlock;
        if (tier == Tier.ULTRA) return ultraBlock;
        return normalBlock;
    }

    public Tier getTierFromMaterial(Material mat) {
        if (mat == normalBlock) return Tier.NORMAL;
        if (mat == rareBlock)   return Tier.RARE;
        if (mat == ultraBlock)  return Tier.ULTRA;
        return null;
    }

    public ItemStack createLuckyBlockItem(Tier tier, int amount) {
        ItemStack item = new ItemStack(getMaterial(tier), amount);
        var meta = item.getItemMeta();

        Component name;
        if (tier == Tier.ULTRA) {
            name = Component.text("✦ Ultra Lucky Block", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
        } else if (tier == Tier.RARE) {
            name = Component.text("✦ Rare Lucky Block", NamedTextColor.AQUA, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
        } else {
            name = Component.text("✦ Lucky Block", NamedTextColor.YELLOW, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false);
        }

        String tierLabel;
        if (tier == Tier.ULTRA) {
            tierLabel = "§dTier: Ultra";
        } else if (tier == Tier.RARE) {
            tierLabel = "§bTier: Rare";
        } else {
            tierLabel = "§eTier: Normal";
        }

        meta.displayName(name);
        meta.lore(List.of(
                Component.text(tierLabel).decoration(TextDecoration.ITALIC, false),
                Component.text("Break to trigger a random event!", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));
        item.setItemMeta(meta);
        return item;
    }

    public void triggerEvent(Player player, Location loc, Tier tier) {
        int roll = random.nextInt(100);
        if (tier == Tier.ULTRA) {
            triggerUltra(player, loc, roll);
        } else if (tier == Tier.RARE) {
            triggerRare(player, loc, roll);
        } else {
            triggerNormal(player, loc, roll);
        }
    }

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
            eventAirdrop(player, loc, Tier.ULTRA);
            eventRandomEnchantedGear(player, true);
            eventMultipleEffects(player);
            announce(player, "§d§l✦ JACKPOT! ✦", "§dYou hit the ultra jackpot!");
        }
    }

    private void eventRandomItems(Player player, Location loc, boolean better) {
        Material[] pool = better ? RARE_ITEM_POOL : NORMAL_ITEM_POOL;
        int count = random.nextInt(3) + 2;
        announce(player, "§e✦ Random Items!", "§7Some items have appeared...");
        for (int i = 0; i < count; i++) {
            Material mat = pool[random.nextInt(pool.length)];
            int qty = 1 + random.nextInt(better ? 12 : 6);
            loc.getWorld().dropItemNaturally(loc, new ItemStack(mat, qty));
        }
    }

    private void eventRareItems(Player player) {
        announce(player, "§d✦ Rare Treasure!", "§dSome extremely rare items have appeared!");
        Material[] rares = {
            Material.NETHERITE_INGOT, Material.ELYTRA, Material.TOTEM_OF_UNDYING,
            Material.ENCHANTED_GOLDEN_APPLE, Material.NETHER_STAR
        };
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            Material mat = rares[random.nextInt(rares.length)];
            player.getLocation().getWorld().dropItemNaturally(player.getLocation(), new ItemStack(mat, 1));
        }
    }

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
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= 3) {
                    loc.getWorld().createExplosion(loc, 5.5f, false, false);
                    cancel();
                    return;
                }
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, (float)(0.5 + ticks * 0.3));
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 10L);
    }

    private void eventLightningStrike(Player player, Location loc, boolean damage) {
        announce(player, "§e✦ Lightning Strike!", "§eBOLT FROM THE SKY!");
        if (damage) {
            loc.getWorld().strikeLightning(loc);
        } else {
            loc.getWorld().strikeLightningEffect(loc);
        }
    }

    private void eventSpawnMobs(Player player, Location loc, Tier tier) {
        List<EntityType> pool;
        int count;
        if (tier == Tier.ULTRA) {
            pool = Arrays.asList(EntityType.WITHER_SKELETON, EntityType.EVOKER, EntityType.RAVAGER);
            count = 1 + random.nextInt(3);
        } else if (tier == Tier.RARE) {
            pool = Arrays.asList(EntityType.CAVE_SPIDER, EntityType.WITCH, EntityType.PILLAGER, EntityType.HUSK, EntityType.STRAY);
            count = 3 + random.nextInt(3);
        } else {
            pool = Arrays.asList(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER);
            count = 2 + random.nextInt(3);
        }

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

    private void eventMobCircle(Player player, Location loc, Tier tier) {
        List<EntityType> pool;
        int count;
        if (tier == Tier.ULTRA) {
            pool = Arrays.asList(EntityType.WITHER_SKELETON, EntityType.EVOKER, EntityType.WITCH);
            count = 4;
        } else {
            pool = Arrays.asList(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER);
            count = 6;
        }
        announce(player, "§c✦ You're Surrounded!", "§cA ring of monsters appears!");

        EntityType chosen = pool.get(random.nextInt(pool.size()));
        for (int i = 0; i < count; i++) {
            double angle = (2 * Math.PI / count) * i;
            double x = loc.getX() + Math.cos(angle) * 3;
            double z = loc.getZ() + Math.sin(angle) * 3;
            loc.getWorld().spawnEntity(new Location(loc.getWorld(), x, loc.getY(), z), chosen);
        }
    }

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

        int durationTicks;
        int amplifier;
        if (tier == Tier.ULTRA) {
            durationTicks = 20 * 120;
            amplifier = 2;
        } else if (tier == Tier.RARE) {
            durationTicks = 20 * 60;
            amplifier = 1;
        } else {
            durationTicks = 20 * 30;
            amplifier = 0;
        }

        player.addPotionEffect(new PotionEffect(chosen, durationTicks, amplifier));
        String color = isGood ? "§a" : "§c";
        announce(player, color + "✦ Potion Effect!",
                color + formatName(chosen.getName()) + " " + (amplifier + 1) + " for " + (durationTicks / 20) + "s");
    }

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

    private void eventSmallLootDrop(Player player, Location loc) {
        announce(player, "§a✦ Loot Drop!", "§7Some goodies have appeared!");
        Material[] loot = {Material.IRON_INGOT, Material.GOLD_INGOT, Material.BREAD, Material.ARROW,
                Material.COOKED_BEEF, Material.LEATHER_CHESTPLATE, Material.IRON_SWORD};
        int count = 2 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            loc.getWorld().dropItemNaturally(loc, new ItemStack(loot[random.nextInt(loot.length)], 1 + random.nextInt(8)));
        }
    }

    private void eventAirdrop(Player player, Location loc, Tier tier) {
        announce(player, "§b✦ AIRDROP!", "§bLook up! Supplies incoming!");

        Location dropLoc = loc.clone().add(
                (random.nextDouble() - 0.5) * 10,
                30,
                (random.nextDouble() - 0.5) * 10
        );

        Material[] lootPool = tier == Tier.ULTRA ? ULTRA_AIRDROP_POOL : RARE_AIRDROP_POOL;
        int count = tier == Tier.ULTRA ? 6 + random.nextInt(5) : 4 + random.nextInt(4);

        new BukkitRunnable() {
            @Override
            public void run() {
                for (int i = 0; i < count; i++) {
                    Material mat = lootPool[random.nextInt(lootPool.length)];
                    int qty = 1 + random.nextInt(tier == Tier.ULTRA ? 8 : 4);
                    dropLoc.getWorld().dropItemNaturally(dropLoc, new ItemStack(mat, qty));
                }
                dropLoc.getWorld().playSound(dropLoc, Sound.ENTITY_ITEM_PICKUP, 1f, 0.5f);
                dropLoc.getWorld().spawnParticle(Particle.EXPLOSION, dropLoc, 5);
            }
        }.runTaskLater(plugin, 40L);
    }

    private void eventRandomEnchantedGear(Player player, boolean ultra) {
        announce(player, "§6✦ Enchanted Gear!", ultra ? "§6Legendary equipment!" : "§6Some enchanted gear!");

        Material[] weapons = ultra
                ? new Material[]{Material.DIAMOND_SWORD, Material.DIAMOND_AXE, Material.TRIDENT}
                : new Material[]{Material.IRON_SWORD, Material.IRON_AXE, Material.BOW};
        Material[] armor = ultra
                ? new Material[]{Material.DIAMOND_CHESTPLATE, Material.DIAMOND_HELMET, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS}
                : new Material[]{Material.IRON_CHESTPLATE, Material.IRON_HELMET, Material.IRON_LEGGINGS, Material.IRON_BOOTS};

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
