package me.clip.deluxetags.gui;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Represents a displayable item within DeluxeTags GUI.
 * Supports both vanilla materials and custom ItemStacks (e.g. from ItemsAdder).
 */
public class DisplayItem {

    private Material material;
    private short data;
    private String name;
    private List<String> lore;
    private ItemStack customItemStack;

    // --- Vanilla constructor ---
    public DisplayItem(Material material, short data, String name, List<String> lore) {
        this.material = material;
        this.data = data;
        this.name = name;
        this.lore = lore;
        this.customItemStack = null;
    }

    // --- Custom ItemStack constructor (e.g. ItemsAdder) ---
    public DisplayItem(ItemStack stack, String name, List<String> lore) {
        this.material = stack != null ? stack.getType() : Material.AIR;
        this.data = 0;
        this.name = name;
        this.lore = lore;
        this.customItemStack = stack;
    }

    // --- Getters & setters ---
    public Material getMaterial() {
        return material;
    }

    public void setMaterial(Material material) {
        this.material = material;
    }

    public short getData() {
        return data;
    }

    public void setData(short data) {
        this.data = data;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = lore;
    }

    public ItemStack getCustomItemStack() {
        return customItemStack;
    }

    public void setCustomItemStack(ItemStack customItemStack) {
        this.customItemStack = customItemStack;
    }

    /**
     * Returns a ready-to-display ItemStack for use in GUIs.
     * Automatically prefers the ItemsAdder stack if present.
     */
    public ItemStack asItemStack() {
        // ✅ Preserve full IA model/NBT if custom
        if (customItemStack != null) {
            return customItemStack.clone();
        }

        ItemStack item = new ItemStack(material != null ? material : Material.AIR, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', name));
            }
            if (lore != null && !lore.isEmpty()) {
                lore.replaceAll(line -> org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
