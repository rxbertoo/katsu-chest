package com.github.maazapan.katsuchest.sql;

import com.github.maazapan.katsuchest.KatsuChest;
import com.github.maazapan.katsuchest.chest.CustomChest;
import com.github.maazapan.katsuchest.chest.types.FriendChest;
import com.github.maazapan.katsuchest.chest.types.KeyChest;
import com.github.maazapan.katsuchest.chest.types.PanelChest;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Type;
import java.sql.*;
import java.util.List;
import java.util.UUID;

public class SQLManager {

    private final KatsuChest plugin;
    private Connection connection;

    public SQLManager(KatsuChest plugin) {
        this.plugin = plugin;
    }

    /**
     * Connect to the database, either SQLite or MySQL.
     * If SQLite is enabled, it will connect to the SQLite database.
     */
    public void connect() {
        FileConfiguration config = plugin.getConfig();
        try {

            if (!config.getBoolean("config.database.enable")) {
                connection = DriverManager.getConnection("jdbc:sqlite:" + plugin.getDataFolder() + "/database.db");
                plugin.getLogger().info("Success Connected to SQLite!");

            } else {
                String host = config.getString("config.database.host");
                String port = config.getString("config.database.port");

                String username = config.getString("config.database.username");
                String password = config.getString("config.database.password");
                String database = config.getString("config.database.database");

                connection = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + database, username, password);
                plugin.getLogger().info("Success Connected to MySQL!");
            }

            this.createDatabase();

        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to connect to database! ");
            e.printStackTrace();
        }
    }

    /**
     * Disconnect from the database.
     * This will close the connection to the database.
     */
    public void disconnect() {
        try {
            if (connection == null) return;
            connection.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Create the database table.
     * This will create the table if it does not exist.
     */
    private void createDatabase() throws SQLException {
        Statement statement = connection.createStatement();
        statement.execute("CREATE TABLE IF NOT EXISTS katsuchest (chestUUID VARCHAR(36) NOT NULL UNIQUE, ownerUUID VARCHAR(36),  chest TEXT, chest_data TEXT)");
    }


    /**
     * Save the chest to the database.
     * This will save the chest to the database.
     *
     * @param chestUUID Chest UUID
     * @param chest     Custom Chest
     */
    public void saveChest(UUID chestUUID, CustomChest chest) {

        try {
            PreparedStatement preparedStatement = connection.prepareStatement("INSERT INTO katsuchest(chestUUID, ownerUUID, chest, chest_data) VALUES (?, ?, ?, ?)");

            preparedStatement.setString(1, chestUUID.toString());
            preparedStatement.setString(2, chest.getOwner().toString());
            preparedStatement.setString(3, chest.toString());

            switch (chest.getType()) {
                case PANEL_CHEST: {
                    PanelChest panelChest = (PanelChest) chest;

                    if (panelChest.hasPassword()) {
                        preparedStatement.setString(4, panelChest.getPassword());

                    } else {
                        preparedStatement.setString(4, "");
                    }
                }
                break;

                case FRIEND_CHEST: {
                    FriendChest friendChest = (FriendChest) chest;
                    preparedStatement.setString(4, friendChest.getOwner().toString());
                }
                break;

                case KEY_CHEST: {
                    KeyChest keyChest = (KeyChest) chest;
                    preparedStatement.setString(4, String.valueOf(keyChest.getKeyAmount()));
                }
                break;
            }

            preparedStatement.execute();
            preparedStatement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Update the chest in the database.
     * This will update the chest in the database.
     *
     * @param chestUUID Chest UUID
     * @param chest     Custom Chest
     */
    public void updateChest(UUID chestUUID, CustomChest chest) {
        try {
            PreparedStatement preparedStatement = connection.prepareStatement("UPDATE katsuchest SET chest = ?, chest_data = ? WHERE chestUUID = ?");
            preparedStatement.setString(1, chest.toString());

            switch (chest.getType()) {
                case PANEL_CHEST: {
                    PanelChest panelChest = (PanelChest) chest;

                    if (panelChest.hasPassword()) {
                        preparedStatement.setString(2, panelChest.getPassword());

                    } else {
                        preparedStatement.setString(2, "");
                    }
                }
                break;

                case FRIEND_CHEST: {
                    FriendChest friendChest = (FriendChest) chest;
                    preparedStatement.setString(2, friendChest.getFriends().toString());
                }
                break;

                case KEY_CHEST: {
                    KeyChest keyChest = (KeyChest) chest;
                    preparedStatement.setString(2, String.valueOf(keyChest.getKeyAmount()));
                }
                break;
            }

            preparedStatement.setString(3, chestUUID.toString());

            preparedStatement.execute();
            preparedStatement.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    /**
     * Get the chest from the chestUUID.
     * This will get the chest from the chestUUID and return it.
     *
     * @param chestUUID Chest UUID
     * @return CustomChest
     */
    public CustomChest getChestFromUUID(UUID chestUUID) {
        try {

            PreparedStatement preparedStatement = connection.prepareStatement("SELECT * FROM katsuchest WHERE chestUUID = ?");
            preparedStatement.setString(1, chestUUID.toString());

            ResultSet resultSet = preparedStatement.executeQuery();
            if (!resultSet.next()) return null;

            CustomChest chest = CustomChest.fromString(resultSet.getString("chest"));
            String chestData = resultSet.getString("chest_data");

            switch (chest.getType()) {

                case PANEL_CHEST: {
                    PanelChest panelChest = (PanelChest) chest;

                    if (chestData.isEmpty()) {
                        panelChest.hasPassword(false);
                        return panelChest;
                    }
                    panelChest.hasPassword(true);
                    panelChest.setPassword(chestData);

                    return panelChest;
                }

                case FRIEND_CHEST: {
                    chestData = chestData.replaceAll("[\\[\\]']+", "");
                    FriendChest friendChest = (FriendChest) chest;

                    for (String a : chestData.split(", ")) {
                        friendChest.getFriends().add(UUID.fromString(a));
                    }

                    return friendChest;
                }

                case KEY_CHEST: {
                    KeyChest keyChest = (KeyChest) chest;
                    keyChest.setKeyAmount(Integer.parseInt(chestData));
                    return keyChest;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }


    /**
     * Check if the chest exist in the database.
     *
     * @param chestUUID Chest UUID
     * @return boolean
     */
    public boolean existChest(UUID chestUUID) {
        try {
            PreparedStatement preparedStatement = connection.prepareStatement("SELECT * FROM katsuchest WHERE chestUUID = ?");
            preparedStatement.setString(1, chestUUID.toString());

            ResultSet resultSet = preparedStatement.executeQuery();
            return resultSet.next();

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }


    /**
     * Get amount of chest placed by the player.
     * This will get the amount of chest placed by the player and return it.
     *
     * @param ownerUUID Player UUID
     * @return int
     */
    public int getAmountChestPlaced(UUID ownerUUID) {
        try {
            PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM katsuchest WHERE ownerUUID = ?");
            statement.setString(1, ownerUUID.toString());

            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * Check if the player is the owner of the chest.
     *
     * @param ownerUUID Player UUID
     * @param chestUUID Chest UUID
     * @return boolean
     */
    public boolean isOwnerChest(UUID ownerUUID, UUID chestUUID) {
        try {
            PreparedStatement statement = connection.prepareStatement("SELECT * FROM katsuchest WHERE ownerUUID = ? AND chestUUID = ?");
            statement.setString(1, ownerUUID.toString());
            statement.setString(2, chestUUID.toString());

            ResultSet resultSet = statement.executeQuery();
            return resultSet.next();

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Remove the chest from the database.
     *
     * @param chestUUID Chest UUID
     */
    public void removeChest(UUID chestUUID) {

        try {
            PreparedStatement statement = connection.prepareStatement("DELETE FROM katsuchest WHERE chestUUID = ?");
            statement.setString(1, chestUUID.toString());
            statement.execute();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
