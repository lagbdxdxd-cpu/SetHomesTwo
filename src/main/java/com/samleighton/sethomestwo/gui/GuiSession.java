
package com.samleighton.sethomestwo.gui;

import com.samleighton.sethomestwo.models.Home;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class GuiSession {

    private final HomesGui homesGui;
    private GuiScreen activeScreen;

    public GuiSession(HomesGui homesGui) {
        this.homesGui = homesGui;
    }

    public HomesGui getHomesGui() {
        return homesGui;
    }

    public GuiScreen getActiveScreen() {
        return activeScreen;
    }

    public void setActiveScreen(GuiScreen activeScreen) {
        this.activeScreen = activeScreen;
    }

    public void openHomeList(Player player) {
        setActiveScreen(homesGui);
        homesGui.displayInventory(player);
    }

    public void openHomeActions(Player player, Home home) {
        HomeActionsGui actions = new HomeActionsGui(player, home);
        setActiveScreen(actions);
        actions.displayInventory(player);
    }

    public void openHomeIcon(Player player, Home home) {
        HomeIconGui iconGui = new HomeIconGui(player, home);
        setActiveScreen(iconGui);
        iconGui.displayInventory(player);
    }

    public void handleClick(InventoryClickEvent event) {
        if (activeScreen == null) return;
        if (!event.getInventory().equals(activeScreen.getInventory())) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;

        activeScreen.onClick(event, this);
    }

    public void handleDrag(InventoryDragEvent event) {
        if (activeScreen == null) return;
        if (!event.getInventory().equals(activeScreen.getInventory())) return;

        // Prevent Bukkit from actually moving the item into the menu.
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;

        activeScreen.onDrag(event, this);
    }
}
