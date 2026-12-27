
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public class HomesGui implements GuiScreen {

    private static final int INVENTORY_SIZE = 54;
    private static final int INVENTORY_SLOTS_AVAILABLE = 45;

    private final Inventory inv;
    private final Map<Integer, List<Home>> pagesMap = new HashMap<>();

    private int currentPage = 0;
    private int maxPages = 1;

    private final boolean isOwnList;

    public HomesGui(Player player) {
        String title = ConfigUtil.getConfig().getString("inventoryTitle", "Your homes");
        this.inv = Bukkit.createInventory((InventoryHolder) player, INVENTORY_SIZE, title);
        this.isOwnList = true;
    }

    public HomesGui(Player player, String title) {
        this.inv = Bukkit.createInventory((InventoryHolder) player, INVENTORY_SIZE, title);
        this.isOwnList = false;
    }

    public void setHomes(List<Home> homes) {
        pagesMap.clear();
        currentPage = 0;

        if (homes == null || homes.isEmpty()) {
            maxPages = 1;
            pagesMap.put(0, new ArrayList<>());
            return;
        }

        // Cast to double BEFORE division so partial pages are counted.
        maxPages = Math.max(
                1,
                (int) Math.ceil((double) homes.size() / INVENTORY_SLOTS_AVAILABLE)
        );

        for (int i = 0; i < maxPages; i++) {
            pagesMap.put(i, new ArrayList<>());
        }

        int pageToBuild = 0;
        int slotIndex = 0;

        for (Home home : homes) {
            if (slotIndex == INVENTORY_SLOTS_AVAILABLE) {
                slotIndex = 0;
                pageToBuild++;
            }

            pagesMap.get(pageToBuild).add(home);
            slotIndex++;
        }
    }

    @Override
    public void displayInventory(Player player) {
        inv.clear();

        List<Home> homesForDisplay = pagesMap.get(currentPage);

        if (homesForDisplay == null || homesForDisplay.isEmpty()) {
            player.closeInventory();
            ChatUtils.sendInfo(
                    (CommandSender) player,
                    ConfigUtil.getConfig().getString(
                            "noHomes",
                            UserInfo.NO_HOMES.getValue()
                    )
            );
            return;
        }

        boolean showManageHint =
                isOwnList && player.hasPermission("sh2.manage-homes");

        for (Home home : homesForDisplay) {
            Material homeMaterial = Material.matchMaterial(home.getMaterial());

            // Use a safe default if the saved material is invalid.
            if (homeMaterial == null || !homeMaterial.isItem()) {
                homeMaterial = Material.WHITE_WOOL;
            }

            inv.addItem(createGuiItem(homeMaterial, home, showManageHint));
        }

        if (maxPages <= 1) {
            player.openInventory(inv);
            return;
        }

        Material backPageMaterial = Material.matchMaterial(
                ConfigUtil.getConfig().getString(
                        "previousPageItem",
                        "red_stained_glass_pane"
                )
        );

        Material nextPageMaterial = Material.matchMaterial(
                ConfigUtil.getConfig().getString(
                        "nextPageItem",
                        "green_stained_glass_pane"
                )
        );

        if (backPageMaterial == null || !backPageMaterial.isItem()) {
            backPageMaterial = Material.RED_STAINED_GLASS_PANE;
        }

        if (nextPageMaterial == null || !nextPageMaterial.isItem()) {
            nextPageMaterial = Material.GREEN_STAINED_GLASS_PANE;
        }

        ItemStack prevPageItem = new ItemStack(backPageMaterial);
        ItemMeta prevPageItemMeta = prevPageItem.getItemMeta();

        if (prevPageItemMeta != null) {
            prevPageItemMeta.setDisplayName(ChatColor.DARK_RED + "Previous Page");
            prevPageItem.setItemMeta(prevPageItemMeta);
        }

        ItemStack nextPageItem = new ItemStack(nextPageMaterial);
        ItemMeta nextPageItemMeta = nextPageItem.getItemMeta();

        if (nextPageItemMeta != null) {
            nextPageItemMeta.setDisplayName(ChatColor.DARK_GREEN + "Next Page");
            nextPageItem.setItemMeta(nextPageItemMeta);
        }

        if (currentPage > 0) {
            inv.setItem(45, prevPageItem);
        }

        if (currentPage < maxPages - 1) {
            inv.setItem(53, nextPageItem);
        }

        player.openInventory(inv);
    }

    protected ItemStack createGuiItem(
            Material mat,
            @NotNull Home home,
            boolean showManageHint
    ) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(home.getName());

        List<String> lore = new ArrayList<>();

        if (home.getDescription() != null
                && !home.getDescription().trim().isEmpty()) {
            lore.add(ChatColor.GRAY.toString());
        }

        // Display all three coordinates.
        lore.add(
                ChatColor.GRAY + "X: " + ChatColor.WHITE
                        + (int) Math.floor(home.getX())
                        + ChatColor.GRAY + "  Y: " + ChatColor.WHITE
                        + (int) Math.floor(home.getY())
                        + ChatColor.GRAY + "  Z: " + ChatColor.WHITE
                        + (int) Math.floor(home.getZ())
        );

        if (showManageHint) {
            String hint = ChatColor.translateAlternateColorCodes(
                    '&',
                    ConfigUtil.getConfig().getString(
                            "manageHomeHint",
                            "&7Right click to edit home"
                    )
            );

            if (!hint.trim().isEmpty()) {
                lore.add(hint);
            }
        }

        meta.setLore(lore);

        NamespacedKey homeKey = new NamespacedKey(
                (Plugin) SetHomesTwo.instance(),
                "home"
        );

        meta.getPersistentDataContainer().set(
                homeKey,
                new PersistentHome(),
                home
        );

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

        if (clickedItem == null
                || clickedItem.getType().isAir()
                || clickedItem.getItemMeta() == null) {
            return;
        }

        Player player = (Player) event.getWhoClicked();

        NamespacedKey homeKey = new NamespacedKey(
                (Plugin) SetHomesTwo.instance(),
                "home"
        );

        if (!clickedItem.getItemMeta()
                .getPersistentDataContainer()
                .has(homeKey, new PersistentHome())) {

            Material backPageMaterial = Material.matchMaterial(
                    ConfigUtil.getConfig().getString(
                            "previousPageItem",
                            "red_stained_glass_pane"
                    )
            );

            Material nextPageMaterial = Material.matchMaterial(
                    ConfigUtil.getConfig().getString(
                            "nextPageItem",
                            "green_stained_glass_pane"
                    )
            );

            if (backPageMaterial == null) {
                backPageMaterial = Material.RED_STAINED_GLASS_PANE;
            }

            if (nextPageMaterial == null) {
                nextPageMaterial = Material.GREEN_STAINED_GLASS_PANE;
            }

            if (!clickedItem.getType().equals(backPageMaterial)
                    && !clickedItem.getType().equals(nextPageMaterial)) {
                return;
            }

            UsageCounters counters = SetHomesTwo.instance().getUsageCounters();

            if (clickedItem.getType().equals(backPageMaterial)) {
                if (currentPage > 0) {
                    currentPage--;
                    counters.increment(
                            UsageCounters.Family.GUI_ACTION,
                            "page-previous"
                    );
                }
            }

            if (clickedItem.getType().equals(nextPageMaterial)) {
                if (currentPage < maxPages - 1) {
                    currentPage++;
                    counters.increment(
                            UsageCounters.Family.GUI_ACTION,
                            "page-next"
                    );
                }
            }

            displayInventory(player);
            return;
        }

        ItemMeta clickedItemMeta = clickedItem.getItemMeta();

        Home home = clickedItemMeta.getPersistentDataContainer().get(
                homeKey,
                new PersistentHome()
        );

        if (home == null) {
            return;
        }

        if (event.isRightClick() && isOwnList) {
            if (!player.hasPermission("sh2.manage-homes")) {
                return;
            }

            HomesDao homesDao = new HomesDao();

            Home fresh = (home.getId() == null)
                    ? null
                    : homesDao.getById(
                            player.getUniqueId(),
                            home.getId().intValue()
                    );

            if (fresh == null) {
                player.closeInventory();

                ChatUtils.sendError(
                        (CommandSender) player,
                        ConfigUtil.getConfig().getString(
                                "homeNoLongerExists",
                                UserError.HOME_NO_LONGER_EXISTS.getValue()
                        )
                );

                return;
            }

            session.openHomeActions(player, fresh);
            return;
        }

        player.closeInventory();

        SetHomesTwo.instance().getUsageCounters().increment(
                UsageCounters.Family.GUI_ACTION,
                "teleport"
        );

        home.teleport(player);
    }
}
