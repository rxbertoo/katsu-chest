package com.github.maazapan.katsuchest.chest.manager;

import com.github.maazapan.katsuchest.KatsuChest;
import com.github.maazapan.katsuchest.api.ChestPlaceEvent;
import com.github.maazapan.katsuchest.chest.CustomChest;
import com.github.maazapan.katsuchest.chest.enums.ChestType;
import com.github.maazapan.katsuchest.sql.SQLManager;
import com.github.maazapan.katsuchest.utils.KatsuUtils;
import com.github.maazapan.katsuchest.utils.itemstack.ItemBuilder;
import de.tr7zw.changeme.nbtapi.NBTBlock;
import de.tr7zw.changeme.nbtapi.NBTItem;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.UUID;

public class ChestManager {

    private final SQLManager sqlManager;
    private final KatsuChest plugin;

    public ChestManager(KatsuChest plugin) {
        this.sqlManager = plugin.getSqlManager();
        this.plugin = plugin;
    }

    /**
     * Create a custom chest.
     *
     * @param chestType ChestType
     * @return ItemStack Custom Chest
     */
    public ItemStack getCustomChestItem(ChestType chestType) {

        return new ItemBuilder()
                .fromConfig(plugin.getConfig(), "config.custom-chest." + chestType + ".chest-item")
                .setNBT("katsu_chest_type", chestType.toString())
                .toItemStack();
    }

    /**
     * Get the chest key.
     *
     * @param customChest KeyChest
     */
    public void addChestKey(Player player, CustomChest customChest) {
        String x = String.valueOf(customChest.getLocation().getBlockX());
        String y = String.valueOf(customChest.getLocation().getBlockY());
        String z = String.valueOf(customChest.getLocation().getBlockZ());

        String world = customChest.getLocation().getWorld().getName();

        ItemStack itemStack = new ItemBuilder()
                .fromConfig(plugin.getConfig(), "config.custom-chest.KEY_CHEST.chest-key")
                .replace("%x%", x)
                .replace("%y%", y)
                .replace("%z%", z)
                .replace("%world%", world)
                .setNBT("katsu_chest_uuid", customChest.getUUID())
                .setNBT("katsu_chest_key", "key")
                .toItemStack();

        // If the player's inventory is full, then we drop the key.
        if (player.getInventory().firstEmpty() == -1) {
            Vector vector = player.getLocation().getDirection().multiply(0.2);
            Location location = player.getLocation().add(0, 1.4, 0);

            Item item = player.getWorld().dropItem(location, itemStack);
            item.setVelocity(vector);
            return;
        }
        player.getInventory().addItem(itemStack);
    }


    /**
     * Check if the player can place a chest.
     * and if the near are chests.
     *
     * @param location Location
     * @return boolean
     */
    public boolean canPlaceChest(Location location) {
        Location blockLocation = location.clone();

        int[][] offsets = {
                {-1, 0, 0},
                {0, 0, 1},
                {1, 0, 0},
                {0, 0, -1}};

        for (int[] offset : offsets) {
            Location loc = blockLocation.clone().add(offset[0], offset[1], offset[2]);

            if (loc.getBlock().getType() == Material.AIR) continue;
            return !isCustomChest(loc.getBlock());
        }
        return true;
    }

    /**
     * Place a custom chest.
     *
     * @param player    Player
     * @param location  Location
     * @param chestType ChestType
     */
    public void placeCustomChest(Player player, Location location, ChestType chestType) {
        ChestCreator chestCreator = new ChestCreator(plugin);
        CustomChest customChest = chestCreator.create(player, location, chestType);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Chest chest = (Chest) location.getBlock().getState();
            // Call the event.
            ChestPlaceEvent chestPlaceEvent = new ChestPlaceEvent(customChest, player, chest);
            plugin.getServer().getPluginManager().callEvent(chestPlaceEvent);

            sqlManager.saveChest(customChest.getUUID(), customChest);
        }, 2L);
    }

    /**
     * Remove a custom chest.
     *
     * @param chestUUID Chest UUID
     * @param ownerUUID Player UUID
     */
    public void removeChest(UUID chestUUID, UUID ownerUUID) {
        CustomChest customChest = sqlManager.getChestFromUUID(chestUUID);

        if (customChest == null || !customChest.getOwner().equals(ownerUUID)) return;
        // The List of armor stands near the chest.
        ArmorStand armorStand = KatsuUtils.chestArmorStand(customChest.getLocation(), chestUUID);

        if (armorStand != null) {
            armorStand.remove();
        }
        sqlManager.removeChest(chestUUID);
    }

    /**
     * Remove a custom chest if the chest is not on the map.
     * And you can use if the chest is a bug.
     *
     * @param chestUUID Chest UUID
     * @param location  Block Location
     */
    public void removeChest(UUID chestUUID, Location location) {
        ArmorStand armorStand = KatsuUtils.chestArmorStand(location, chestUUID);

        if (armorStand != null) {
            armorStand.remove();
        }
    }

    /**
     * Check if the player is the owner of the chest.
     *
     * @param chestUUID Chest UUID
     * @param ownerUUID Player UUID
     * @return boolean
     */
    public boolean isChestOwner(UUID chestUUID, UUID ownerUUID) {
        return sqlManager.isOwnerChest(ownerUUID, chestUUID);
    }

    /**
     * Get the number of chests placed by the player.
     *
     * @param ownerUUID Player UUID
     * @return int
     */
    public int getAmountChestPlaced(UUID ownerUUID) {
        return sqlManager.getAmountChestPlaced(ownerUUID);
    }

    /**
     * Get CustomChest from UUID
     *
     * @param chestUUID Custom Chest UUID
     * @return CustomChest
     */
    public CustomChest getCustomChest(UUID chestUUID) {
        if (chestUUID == null) return null;
        return sqlManager.getChestFromUUID(chestUUID);
    }


    /**
     * Get CustomChest from Block
     *
     * @param block Block
     * @return CustomChest
     */
    public CustomChest getCustomChest(Block block) {
        if (block == null) return null;
        NBTBlock nbtBlock = new NBTBlock(block);
        return sqlManager.getChestFromUUID(nbtBlock.getData().getUUID("katsu_chest_uuid"));
    }

    /**
     * Checks if the block is a custom chest.
     *
     * @param block Block
     * @return boolean
     */
    public boolean isCustomChest(Block block) {
        return new NBTBlock(block).getData().hasTag("katsu_chest_uuid");
    }

    /**
     * Checks if the item is a custom chest.
     *
     * @param itemStack ItemStack
     * @return boolean
     */
    public boolean isCustomChest(ItemStack itemStack) {
        return new NBTItem(itemStack).hasTag("katsu_chest_type");
    }

    /**
     * Gets the chest type of the itemstack
     *
     * @param itemStack ItemStack
     * @return ChestType
     */

    public ChestType getChestType(ItemStack itemStack) {
        return ChestType.valueOf(new NBTItem(itemStack).getString("katsu_chest_type"));
    }

    /**
     * Gets the UUID of the custom chest.
     *
     * @param block Block
     * @return UUID
     */
    public UUID getCustomChestUUID(Block block) {
        return new NBTBlock(block).getData().getUUID("katsu_chest_uuid");
    }

    /**
     * Checks if the item is a chest key.
     *
     * @param itemStack ItemStack
     * @return boolean
     */
    public boolean isChestKey(ItemStack itemStack) {
        return new NBTItem(itemStack).hasTag("katsu_chest_key");
    }

    /**
     * Gets the owner of the custom chest.
     *
     * @param block Block
     * @return UUID
     */
    public UUID getCustomChestOwner(Block block) {
        return new NBTBlock(block).getData().getUUID("katsu_chest_owner");
    }

    /**
     * Add a custom chest to the map.
     *
     * @param chestUUID   UUID of the chest
     * @param customChest CustomChest
     */
    public void addChest(UUID chestUUID, CustomChest customChest) {
        sqlManager.saveChest(chestUUID, customChest);
    }

    /**
     * Checks if the chest exists.
     *
     * @param chestUUID Chest UUID
     * @return boolean
     */
    public boolean exists(UUID chestUUID) {
        return sqlManager.existChest(chestUUID);
    }
}
