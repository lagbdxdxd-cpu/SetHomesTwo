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
import java.util.Objects;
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
  private final Inventory inv;
  
  private final int inventoryWidth = 9;
  
  private final int inventoryHeight = 6;
  
  private final int inventorySize = 54;
  
  private final Map<Integer, List<Home>> pagesMap = new HashMap<>();
  
  private int currentPage = 0;
  
  private int maxPages = 1;
  
  private final String defaultBackPageMaterial = "red_stained_glass_pane";
  
  private final String defaultNextPageMaterial = "green_stained_glass_pane";
  
  private final String defaultManageHomeHint = "&7Right click to edit home";
  
  private final boolean isOwnList;
  
  public HomesGui(Player player) {
    String title = ConfigUtil.getConfig().getString("inventoryTitle", "Your homes");
    this.inv = Bukkit.createInventory((InventoryHolder)player, 54, title);
    this.isOwnList = true;
  }
  
  public HomesGui(Player player, String title) {
    this.inv = Bukkit.createInventory((InventoryHolder)player, 54, title);
    this.isOwnList = false;
  }
  
  public void setHomes(List<Home> homes) {
    this.pagesMap.clear();
    int inventorySlotsAvailable = 45;
    this.currentPage = 0;
    this.maxPages = Math.max(1, (int)Math.ceil(homes.size() / inventorySlotsAvailable));
    for (int i = 0; i < this.maxPages; i++)
      this.pagesMap.put(Integer.valueOf(i), new ArrayList<>()); 
    int pageToBuild = 0;
    int slotIndex = 0;
    for (Home home : homes) {
      if (slotIndex == inventorySlotsAvailable) {
        slotIndex = 0;
        pageToBuild++;
      } 
      ((List<Home>)this.pagesMap.get(Integer.valueOf(pageToBuild))).add(home);
      slotIndex++;
    } 
  }
  
  public void displayInventory(Player player) {
    this.inv.clear();
    List<Home> homesForDisplay = this.pagesMap.get(Integer.valueOf(this.currentPage));
    if (homesForDisplay == null || homesForDisplay.isEmpty()) {
      player.closeInventory();
      ChatUtils.sendInfo((CommandSender)player, ConfigUtil.getConfig().getString("noHomes", UserInfo.NO_HOMES.getValue()));
      return;
    } 
    boolean showManageHint = (this.isOwnList && player.hasPermission("sh2.manage-homes"));
    for (Home home : homesForDisplay) {
      this.inv.addItem(new ItemStack[] { createGuiItem(Material.matchMaterial(home.getMaterial()), home, showManageHint) });
    } 
    if (this.maxPages <= 1) {
      player.openInventory(this.inv);
      return;
    } 
    Material backPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("previousPageItem", "red_stained_glass_pane"));
    ItemStack prevPageItem = new ItemStack(Objects.<Material>requireNonNull(backPageMaterial), 1);
    ItemMeta prevPageItemMeta = prevPageItem.getItemMeta();
    ((ItemMeta)Objects.<ItemMeta>requireNonNull(prevPageItemMeta)).setDisplayName(String.valueOf(ChatColor.DARK_RED) + "Previous Page");
    prevPageItem.setItemMeta(prevPageItemMeta);
    Material nextPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("nextPageItem", "green_stained_glass_pane"));
    ItemStack nextPageItem = new ItemStack(Objects.<Material>requireNonNull(nextPageMaterial), 1);
    ItemMeta nextPageItemMeta = nextPageItem.getItemMeta();
    ((ItemMeta)Objects.<ItemMeta>requireNonNull(nextPageItemMeta)).setDisplayName(String.valueOf(ChatColor.DARK_GREEN) + "Next Page");
    nextPageItem.setItemMeta(nextPageItemMeta);
    if (this.currentPage != 0)
      this.inv.setItem(45, prevPageItem); 
    if (this.currentPage != this.maxPages - 1)
      this.inv.setItem(53, nextPageItem); 
    player.openInventory(this.inv);
  }
  
  protected ItemStack createGuiItem(Material mat, @NotNull Home home, boolean showManageHint) {
    ItemStack item = new ItemStack(mat, 1);
    ItemMeta meta = item.getItemMeta();
    ((ItemMeta)Objects.<ItemMeta>requireNonNull(meta)).setDisplayName(home.getName());
    List<String> lore = new ArrayList<>();
    if (home.getDescription() != null && !home.getDescription().trim().isEmpty())
      lore.add(String.valueOf(ChatColor.GRAY) + String.valueOf(ChatColor.GRAY)); 
    lore.add(String.valueOf(ChatColor.GRAY) + "X: " + String.valueOf(ChatColor.GRAY) + String.valueOf(ChatColor.WHITE) + (int)Math.floor(home.getX()) + "  Y: " + String.valueOf(ChatColor.GRAY) + String.valueOf(ChatColor.WHITE) + 
        (int)Math.floor(home.getY()) + "  Z: " + String.valueOf(ChatColor.GRAY) + String.valueOf(ChatColor.WHITE));
    if (showManageHint) {
      String hint = ChatColor.translateAlternateColorCodes('&', 
          
          ConfigUtil.getConfig().getString("manageHomeHint", "&7Right click to edit home"));
      if (!hint.trim().isEmpty())
        lore.add(hint); 
    } 
    meta.setLore(lore);
    NamespacedKey homeKey = new NamespacedKey((Plugin)SetHomesTwo.instance(), "home");
    meta.getPersistentDataContainer().set(homeKey, (PersistentDataType)new PersistentHome(), home);
    item.setItemMeta(meta);
    return item;
  }
  
  public Inventory getInventory() {
    return this.inv;
  }
  
  public void onClick(InventoryClickEvent event, GuiSession session) {
    ItemStack clickedItem = event.getCurrentItem();
    NamespacedKey homeKey = new NamespacedKey((Plugin)SetHomesTwo.instance(), "home");
    if (clickedItem == null || clickedItem.getType().isAir() || clickedItem.getItemMeta() == null)
      return; 
    Player player = (Player)event.getWhoClicked();
    if (!clickedItem.getItemMeta().getPersistentDataContainer().has(homeKey, (PersistentDataType)new PersistentHome())) {
      Material backPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("previousPageItem", "red_stained_glass_pane"));
      Material nextPageMaterial = Material.matchMaterial(ConfigUtil.getConfig().getString("nextPageItem", "green_stained_glass_pane"));
      if (!clickedItem.getType().equals(backPageMaterial) && !clickedItem.getType().equals(nextPageMaterial))
        return; 
      UsageCounters counters = SetHomesTwo.instance().getUsageCounters();
      if (clickedItem.getType().equals(backPageMaterial)) {
        this.currentPage--;
        counters.increment(UsageCounters.Family.GUI_ACTION, "page-previous");
      } 
      if (clickedItem.getType().equals(nextPageMaterial)) {
        this.currentPage++;
        counters.increment(UsageCounters.Family.GUI_ACTION, "page-next");
      } 
      displayInventory(player);
      return;
    } 
    ItemMeta clickedItemMeta = clickedItem.getItemMeta();
    Home home = (Home)clickedItemMeta.getPersistentDataContainer().get(homeKey, (PersistentDataType)new PersistentHome());
    if (home == null)
      return; 
    if (event.isRightClick() && this.isOwnList) {
      if (!player.hasPermission("sh2.manage-homes"))
        return; 
      HomesDao homesDao = new HomesDao();
      Home fresh = (home.getId() == null) ? null : homesDao.getById(player.getUniqueId(), home.getId().intValue());
      if (fresh == null) {
        player.closeInventory();
        ChatUtils.sendError((CommandSender)player, ConfigUtil.getConfig().getString("homeNoLongerExists", UserError.HOME_NO_LONGER_EXISTS.getValue()));
        return;
      } 
      session.openHomeActions(player, fresh);
      return;
    } 
    player.closeInventory();
    SetHomesTwo.instance().getUsageCounters().increment(UsageCounters.Family.GUI_ACTION, "teleport");
    home.teleport(player);
  }
}
