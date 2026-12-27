
package com.samleighton.sethomestwo.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

public interface GuiScreen {

    Inventory getInventory();

    void onClick(InventoryClickEvent event, GuiSession session);

    /**
     * Optional handler for inventory drags.
     * Existing screens do not need to implement this.
     */
    default void onDrag(InventoryDragEvent event, GuiSession session) {
    }
}
