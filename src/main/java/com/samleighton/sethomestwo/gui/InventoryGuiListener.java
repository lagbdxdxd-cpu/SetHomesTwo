
package com.samleighton.sethomestwo.events;

import com.samleighton.sethomestwo.SetHomesTwo;
import com.samleighton.sethomestwo.gui.GuiSession;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class InventoryGuiListener implements Listener {

    private final SetHomesTwo plugin;

    public InventoryGuiListener(SetHomesTwo plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        GuiSession session = plugin.getGuiSessionMap().get(player.getUniqueId());
        if (session == null) return;

        session.handleClick(event);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        GuiSession session = plugin.getGuiSessionMap().get(player.getUniqueId());
        if (session == null) return;

        session.handleDrag(event);
    }
}
