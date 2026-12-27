
package com.samleighton.sethomestwo.gui;

import com.samleighton.sethomestwo.SetHomesTwo;
import com.samleighton.sethomestwo.dao.HomesDao;
import com.samleighton.sethomestwo.datatypes.PersistentHome;
import com.samleighton.sethomestwo.enums.UserError;
import com.samleighton.sethomestwo.enums.UserInfo;
import com.samleighton.sethomestwo.metrics.UsageCounters;
import com.samleighton.sethomestwo.models.Home;
import com.samleighton.sethomestwo.utils.ChatUtils;
import com.samleighton.sethomestwo.utils.ConfigUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class HomesGui implements GuiScreen {
    private final Inventory inv;
    private final int inventoryWidth = 9;
    private final int inventoryHeight = 6;
    private final int inventorySize = inventoryWidth * inventoryHeight;

    private final Map<Integer, List<Home>> pagesMap = new HashMap<>();
    private int currentPage = 0;
    private int maxPages = 1;

    private final String defaultBackPageMaterial = "red_stained_glass_pane";
    private final String defaultNextPageMaterial = "green_stained_glass_pane";
    private final String defaultManageHomeHint = "&7Right click to edit home";

    // True when this screen is the viewer's own home list.
    private final boolean isOwnList;

    public HomesGui(Player player) {
        String title = ConfigUtil.getConfig().getString("inventoryTitle", "Your homes");

        inv = Bukkit.createInventory(player, inventorySize, title);
        this.isOwnList = true;
    }

    public HomesGui(Player player, String title) {
        inv = Bukkit.createInventory(player, inventorySize, title);
        this.isOwnList = false;
    }

    // Ingest players homes into a hash map of home lists for pagination
    public void setHomes(List<Home> homes) {
        pagesMap.clear();

        int inventorySlotsAvailable = inventorySize - inventoryWidth;

        this.currentPage = 0;
        this.maxPages = Math.max(1, (int) Math.ceil((double) homes.size() / inventorySlotsAvailable));

        for (int i = 0; i < this.maxPages; i++) {
            pagesMap.put(i, new ArrayList<>());
        }

        int pageToBuild = 0;
        int slotIndex = 0;
        for (Home home : homes) {
            if (slotIndex == inventorySlotsAvailable) {
                slotIndex = 0;
                pageToBuild++;
            }

            pagesMap.get(pageToBuild).add(home);
            slotIndex++;
        }
    }

    /**
     * Draws the blocks for each home in the inventory.
     */
    public void displayInventory(Player player) {
        inv.clear();

        List<Home> homesForDisplay = pagesMap.get(this.currentPage);

        if (homesForDisplay == null || homesForDisplay.isEmpty()) {
            player.closeInventory();
            ChatUtils.sendInfo(player, ConfigUtil.getConfig().getString("noHomes", UserInfo.NO_HOMES.getValue()));
            return;
        }

        boolean showManageHint = isOwnList && player.hasPermission("sh2.manage-homes");

        for (Home home : homesForDisplay) {
            inv.addItem(createGuiItem(Material.matchMaterial(home.getMaterial()), home, showManageHint));
        }

        if (!(maxPages > 1)) {
            player.openInventory(inv);
            return;
        }

        Material backPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("previousPageItem", defaultBackPageMaterial));
        ItemStack prevPageItem = new ItemStack(Objects.requireNonNull(backPageMaterial), 1);
        ItemMeta prevPageItemMeta = prevPageItem.getItemMeta();
        Objects.requireNonNull(prevPageItemMeta).setDisplayName(ChatColor.DARK_RED + "Previous Page");
        prevPageItem.setItemMeta(prevPageItemMeta);

        Material nextPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("nextPageItem", defaultNextPageMaterial));
        ItemStack nextPageItem = new ItemStack(Objects.requireNonNull(nextPageMaterial), 1);
        ItemMeta nextPageItemMeta = nextPageItem.getItemMeta();
        Objects.requireNonNull(nextPageItemMeta).setDisplayName(ChatColor.DARK_GREEN + "Next Page");
        nextPageItem.setItemMeta(nextPageItemMeta);

        if (currentPage != 0) {
            inv.setItem(inventorySize - inventoryWidth, prevPageItem);
        }

        if (currentPage != maxPages - 1) {
            inv.setItem(inventorySize - 1, nextPageItem);
        }

        player.openInventory(inv);
    }

    /**
     * Create a new item to be placed in the inventory.
     */
    protected ItemStack createGuiItem(final Material mat, @NotNull Home home, boolean showManageHint) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();

        Objects.requireNonNull(meta).setDisplayName(home.getName());

        List<String> lore = new ArrayList<>();

        // Home description
        if (home.getDescription() != null && !home.getDescription().trim().isEmpty()) {
            lore.add(ChatColor.GRAY + home.getDescription());
        }

        // World name
        org.bukkit.World world = Bukkit.getWorld(UUID.fromString(home.getWorld()));
        String worldName = world != null ? world.getName() : "Unknown";

        lore.add(ChatColor.GRAY + "World: " + ChatColor.WHITE + worldName);

        // Home coordinates
        lore.add(ChatColor.GRAY + "X: " + ChatColor.WHITE + (int) Math.floor(home.getX())
                + ChatColor.GRAY + "  Y: " + ChatColor.WHITE + (int) Math.floor(home.getY())
                + ChatColor.GRAY + "  Z: " + ChatColor.WHITE + (int) Math.floor(home.getZ()));

        // Management hint
        if (showManageHint) {
            String hint = ChatColor.translateAlternateColorCodes(
                    '&',
                    ConfigUtil.getConfig().getString("manageHomeHint", defaultManageHomeHint)
            );

            if (!hint.trim().isEmpty()) {
                lore.add(hint);
            }
        }

        meta.setLore(lore);

        // Persist the home to the item
        NamespacedKey homeKey = new NamespacedKey(SetHomesTwo.instance(), "home");
        meta.getPersistentDataContainer().set(homeKey, new PersistentHome(), home);

        item.setItemMeta(meta);

        return item;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    @Override
    public void onClick(InventoryClickEvent event, GuiSession session) {
        ItemStack clickedItem = event.getCurrentItem();
        NamespacedKey homeKey = new NamespacedKey(SetHomesTwo.instance(), "home");

        if (clickedItem == null || clickedItem.getType().isAir() || clickedItem.getItemMeta() == null) return;

        Player player = (Player) event.getWhoClicked();

        if (!clickedItem.getItemMeta().getPersistentDataContainer().has(homeKey, new PersistentHome())) {
            Material backPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("previousPageItem", defaultBackPageMaterial));
            Material nextPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("nextPageItem", defaultNextPageMaterial));

            if (!(clickedItem.getType().equals(backPageMaterial) || clickedItem.getType().equals(nextPageMaterial)))
                return;

            UsageCounters counters = SetHomesTwo.instance().getUsageCounters();

            if (clickedItem.getType().equals(backPageMaterial)) {
                currentPage--;
                counters.increment(UsageCounters.Family.GUI_ACTION, UsageCounters.GUI_PAGE_PREVIOUS);
            }

            if (clickedItem.getType().equals(nextPageMaterial)) {
                currentPage++;
                counters.increment(UsageCounters.Family.GUI_ACTION, UsageCounters.GUI_PAGE_NEXT);
            }

            this.displayInventory(player);
            return;
        }

        ItemMeta clickedItemMeta = clickedItem.getItemMeta();

        Home home = clickedItemMeta.getPersistentDataContainer().get(homeKey, new PersistentHome());

        if (home == null) return;

        if (event.isRightClick() && isOwnList) {
            if (!player.hasPermission("sh2.manage-homes")) return;

            HomesDao homesDao = new HomesDao();
            Home fresh = home.getId() == null ? null : homesDao.getById(player.getUniqueId(), home.getId());

            if (fresh == null) {
                player.closeInventory();
                ChatUtils.sendError(player, ConfigUtil.getConfig().getString("homeNoLongerExists", UserError.HOME_NO_LONGER_EXISTS.getValue()));
                return;
            }

            session.openHomeActions(player, fresh);
            return;
        }

        player.closeInventory();

        SetHomesTwo.instance().getUsageCounters().increment(UsageCounters.Family.GUI_ACTION, UsageCounters.GUI_TELEPORT);

        home.teleport(player);
    }
}
