package me.clip.deluxetags.gui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.clip.deluxetags.DeluxeTags;
import me.clip.deluxetags.utils.MsgUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class TagGUI implements Listener {

    private static HashMap<String, TagGUI> inGUI;
    private final Map<Integer, String> tags;
    private final Map<Integer, ItemStack> items; // ✅ FIXED: store real ItemStacks, not DisplayItems
    private final String displayName;
    private Inventory inventory;
    private int slots;
    private int page;

    private static DeluxeTags plugin;

    public TagGUI(String displayName, int page) {
        this.displayName = displayName;
        this.items = new HashMap<>();
        this.tags = new HashMap<>();
        this.page = page;
    }

    public static void init(DeluxeTags pl) {
        plugin = pl;
        Bukkit.getPluginManager().registerEvents(new TagGUI(null, 0), pl);
    }

    public int getInventorySize() {
        return this.slots;
    }

    public String getInventoryName() {
        return this.displayName;
    }

    public TagGUI clear() {
        this.items.clear();
        this.tags.clear();
        return this;
    }

    public boolean contains(ItemStack item) {
        for (ItemStack stack : this.items.values()) {
            if (stack != null && stack.isSimilar(item)) return true;
        }
        return false;
    }

    public TagGUI setItem(int slot, ItemStack item) {
        if (item == null) return this;
        items.put(slot, item);
        return this;
    }

    public TagGUI setSlots(int slots) {
        this.slots = slots;
        return this;
    }

    public void openInventory(Player player) {
        this.inventory = Bukkit.createInventory(null, slots, MsgUtils.color(displayName));

        for (Map.Entry<Integer, ItemStack> entry : this.items.entrySet()) {
            this.inventory.setItem(entry.getKey(), entry.getValue());
        }

        player.openInventory(this.inventory);

        if (inGUI == null) {
            inGUI = new HashMap<>();
        }
        inGUI.put(player.getName(), this);
    }

    // --- Basic vanilla item creation ---
    public static ItemStack createItem(Material mat, short data, int amount, String displayName, List<String> lore) {
        if (mat == null) return null;
        ItemStack item = new ItemStack(mat, amount);
        if (data > 0) item.setDurability(data);

        ItemMeta itemMeta = item.getItemMeta();
        if (itemMeta == null) return item;

        if (displayName != null)
            itemMeta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', displayName));
        if (lore != null && !lore.isEmpty()) {
            lore.replaceAll(line -> org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
            itemMeta.setLore(lore);
        }
        item.setItemMeta(itemMeta);
        return item;
    }

    // --- Extended version for DisplayItem (supports ItemsAdder) ---
    public static ItemStack createItem(DisplayItem displayItem, int amount) {
        if (displayItem == null) return null;

        // ✅ Use custom ItemsAdder ItemStack if present
        if (displayItem.getCustomItemStack() != null) {
            ItemStack item = displayItem.getCustomItemStack().clone();
            item.setAmount(amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (displayItem.getName() != null)
                    meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', displayItem.getName()));
                if (displayItem.getLore() != null && !displayItem.getLore().isEmpty()) {
                    List<String> lore = displayItem.getLore();
                    lore.replaceAll(line -> org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
                    meta.setLore(lore);
                }
                item.setItemMeta(meta);
            }
            return item;
        }

        // Fallback: vanilla material
        return createItem(displayItem.getMaterial(), displayItem.getData(), amount,
                displayItem.getName(), displayItem.getLore());
    }

    public static boolean hasGUI(Player p) {
        if (inGUI == null) return false;
        return inGUI.containsKey(p.getName()) && inGUI.get(p.getName()) != null;
    }

    public static TagGUI getGUI(Player p) {
        if (!hasGUI(p)) return null;
        return inGUI.get(p.getName());
    }

    public static boolean close(Player p) {
        if (!hasGUI(p)) return false;
        getGUI(p).clear();
        inGUI.remove(p.getName());
        return true;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public static void unload() {
        inGUI = null;
    }

    public Map<Integer, String> getTags() {
        return tags;
    }

    public void setTags(Map<Integer, String> tags) {
        this.tags.clear();
        this.tags.putAll(tags);
    }

    // --- Optional: clickable URL behaviour for "store_item" ---
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();

        if (!hasGUI(player)) return;
        TagGUI gui = getGUI(player);
        if (gui == null || event.getClickedInventory() == null) return;

        event.setCancelled(true); // Prevent item movement

        int slot = event.getRawSlot();
        ItemStack clicked = gui.items.get(slot); // ✅ FIXED: now uses ItemStack
        if (clicked == null || !clicked.hasItemMeta()) return;

        String displayName = clicked.getItemMeta().getDisplayName() != null
                ? org.bukkit.ChatColor.stripColor(clicked.getItemMeta().getDisplayName())
                : "";

        // --- Detect if the clicked item is the store icon ---
        if (displayName.toLowerCase().contains("view store")) {
            String storeUrl = plugin.getConfig().getString("gui.store_item.url");
            if (storeUrl != null && !storeUrl.isEmpty()) {
                player.closeInventory();
                player.sendMessage(MsgUtils.color("&aClick here to open the store: &b" + storeUrl));

                // Run tellraw to make it clickable
                String tellrawCmd = String.format(
                        "tellraw %s {\"text\":\"§a[Click here to open the store]\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"%s\"},\"hoverEvent\":{\"action\":\"show_text\",\"value\":{\"text\":\"Open Webstore in your browser\"}}}",
                        player.getName(), storeUrl);
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), tellrawCmd);

                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
        }
    }
}
