package com.github.maazapan.katsuchest.chest;

import com.github.maazapan.katsuchest.chest.enums.ChestType;
import com.github.maazapan.katsuchest.chest.manager.ChestCreator;
import com.github.maazapan.katsuchest.utils.KatsuUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.json.JSONObject;

import java.util.UUID;

public abstract class CustomChest {

    private UUID owner;
    private final UUID uuid;

    private boolean locked;

    private boolean extractContent;
    private boolean insertContent;

    private final ChestType type;

    private Location location;
    private boolean open;

    public CustomChest(UUID uuid, UUID owner, ChestType type) {
        this.insertContent = false;
        this.extractContent = false;
        this.locked = true;
        this.open = false;
        this.owner = owner;
        this.type = type;
        this.uuid = uuid;
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public ChestType getType() {
        return type;
    }

    public UUID getUUID() {
        return uuid;
    }

    public Location getLocation() {
        return location;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public void setLocation(Location location) {
        this.location = location;
    }


    public boolean isExtractContent() {
        return extractContent;
    }

    public void setExtractContent(boolean extraContent) {
        this.extractContent = extraContent;
    }

    public boolean isInsertContent() {
        return insertContent;
    }

    public void setInsertContent(boolean insertContent) {
        this.insertContent = insertContent;
    }


    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    abstract public void open(Player player);

    abstract public void animation();

    abstract public boolean canOpen(Player player);

    @Override
    public String toString() {
        return "{" +
                "\"ownerUUID\":\"" + owner.toString() + "\"" +
                ", \"chestUUID\":\"" + uuid.toString() + "\"" +
                ", \"locked\":" + locked +
                ", \"extractContent\":" + extractContent +
                ", \"insertContent\":" + insertContent +
                ", \"type\":\"" + type.name() + "\"" +
                ", \"location\":\"" + KatsuUtils.locationToString(location) + "\"" +
                ", \"open\":" + open +
                '}';
    }


    public static CustomChest fromString(String json) {
        JSONObject jsonObject = new JSONObject(json);

        UUID ownerUUID = UUID.fromString(jsonObject.getString("ownerUUID"));
        UUID chestUUID = UUID.fromString(jsonObject.getString("chestUUID"));

        boolean locked = jsonObject.getBoolean("locked");
        boolean extractContent = jsonObject.getBoolean("extractContent");
        boolean insertContent = jsonObject.getBoolean("insertContent");
        boolean open = jsonObject.getBoolean("open");

        ChestType type = ChestType.valueOf(jsonObject.getString("type"));
        Location location = KatsuUtils.stringToLocation(jsonObject.getString("location"));

        CustomChest customChest = ChestCreator.customChest(type, chestUUID, ownerUUID);

        customChest.setOwner(ownerUUID);
        customChest.setLocked(locked);
        customChest.setExtractContent(extractContent);
        customChest.setInsertContent(insertContent);
        customChest.setLocation(location);
        customChest.setOpen(open);

        return customChest;
    }
}

