
package com.samleighton.sethomestwo.gui;

import com.samleighton.sethomestwo.dao.HomesDao;
import com.samleighton.sethomestwo.enums.UserError;
import com.samleighton.sethomestwo.enums.UserSuccess;
import com.samleighton.sethomestwo.models.Home;
import com.samleighton.sethomestwo.utils.ChatUtils;
import com.samleighton.sethomestwo.utils.ConfigUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;

public class HomeIconGui implements GuiScreen {

    private static final int ICON_SLOT = 4;

    private final Inventory inventory;
    private final int homeId;

    public HomeIconGui(Player player, Home home) {
        this.homeId = home.getId();
        this.inventory = Bukkit.createInventory(player, 9, "Change Home Icon");
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void displayInventory(Player player) {
        inventory.clear();

        ItemStack hopper = new ItemStack(Material.HOPPER);
        ItemMeta meta = hopper.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.YELLOW + "Drag item to change");
            meta.setLore(java.util.Arrays.asList(
                    ChatColor.GRAY + "Drag an item from your inventory",
                    ChatColor.GRAY + "onto this hopper to set the home icon.",
                    "",
                    ChatColor.GREEN + "Your item will not be consumed."
            ));
            hopper.setItemMeta(meta);
        }

        inventory.setItem(ICON_SLOT, hopper);
        player.openInventory(inventory);
    }

    @Override
    public void onClick(InventoryClickEvent event, GuiSession session) {
        // The menu is intentionally drag-only.
        // GuiSession already cancels clicks, so nothing else is needed.
    }

    @Override
    public void onDrag(InventoryDragEvent event, GuiSession session) {
        // Only accept a drag that targets the center slot and no other slot.
        if (event.getRawSlots().size() != 1) return;
        if (!event.getRawSlots().contains(ICON_SLOT)) return;

        ItemStack draggedItem = event.getNewItems().get(ICON_SLOT);

        if (draggedItem == null || draggedItem.getType().isAir()) return;

        Material material = draggedItem.getType();

        if (!material.isItem()) {
            Player player = (Player) event.getWhoClicked();
            ChatUtils.sendError(player, ConfigUtil.getConfig().getString(
                    "invalidHomeItem",
                    UserError.INVALID_MATERIAL.getValue()
            ));
            return;
        }

        Player player = (Player) event.getWhoClicked();

        // Re-fetch the home so we never update stale data.
        HomesDao homesDao = new HomesDao();
        Home fresh = homesDao.getById(player.getUniqueId(), homeId);

        if (fresh == null) {
            player.closeInventory();
            ChatUtils.sendError(player, ConfigUtil.getConfig().getString(
                    "homeNoLongerExists",
                    UserError.HOME_NO_LONGER_EXISTS.getValue()
            ));
            refreshHomeList(player, session);
            return;
        }

        fresh.setMaterial(material.name());

        if (!homesDao.update(fresh)) {
            ChatUtils.pluginError(player);
            return;
        }

        String changed = ConfigUtil.getConfig().getString(
                "homeIconChanged",
                UserSuccess.HOME_ICON_CHANGED.getValue()
        );

        ChatUtils.sendSuccess(
                player,
                String.format(changed, fresh.getName(), material.name())
        );

        refreshHomeList(player, session);
    }

    private void refreshHomeList(Player player, GuiSession session) {
        player.closeInventory();

        HomesDao homesDao = new HomesDao(player.hasPermission("sh2.bypass-blacklist"));
        session.getHomesGui().setHomes(homesDao.getAll(player.getUniqueId()));

        session.openHomeList(player);
    }
}
