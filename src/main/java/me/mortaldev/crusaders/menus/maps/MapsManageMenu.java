package me.mortaldev.crusaders.menus.maps;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.choice.GamemodeChoiceMenu;
import me.mortaldev.crusaders.menus.choice.TemplateChoiceMenu;
import me.mortaldev.crusaders.menus.choice.WorldChoiceMenu;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.Collections;

public class MapsManageMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Map map;

  public MapsManageMenu(MenuData menuData, Map map) {
    this.menuData = menuData;
    this.map = map;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Managing: " + map.getId()));
  }

  @Override
  public void decorate(Player player) {
    addButton(0, BackButton());
    addButton(10, DisplayNameButton());
    addButton(12, GamemodeButton());
    addButton(14, WorldButton());
    addButton(16, TemplateButton());
    super.decorate(player);
  }

  private InventoryButton DisplayNameButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NAME_TAG)
                    .name("&3&lDisplay Name")
                    .addLore("&7The display name of the map. Does not use color.")
                    .addLore()
                    .addLore("&3Current:")
                    .addLore("&f" + map.getDisplayName())
                    .addLore()
                    .addLore("&7( click to set )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Display Name")
                  .itemLeft(
                      ItemStackHelper.builder(Material.NAME_TAG).name(map.getDisplayName()).build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText();
                          textEntry = textEntry.trim();
                          if (!textEntry.isBlank()) {
                            map.setDisplayName(textEntry);
                            MapManager.getInstance().update(map);
                          }
                          GUIManager.getInstance()
                              .openGUI(new MapsManageMenu(menuData, map), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton TemplateButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BOOK)
                    .name("&3&lTemplate")
                    .addLore("&7The template that holds the spawn points,")
                    .addLore("&7region points, etc. for this map.")
                    .addLore()
                    .addLore("&3Current:")
                    .addLore(
                        map.getTemplate() != null
                            ? "&f" + map.getTemplate().getId()
                            : "&7[unassigned]")
                    .addLore()
                    .addLore("&7( click to set )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              TemplateChoiceMenu templateChoiceMenu =
                  new TemplateChoiceMenu(
                      (template) -> {
                        if (template != null) {
                          map.setTemplate(template);
                          MapManager.getInstance().update(map);
                        }
                        GUIManager.getInstance().openGUI(new MapsManageMenu(menuData, map), player);
                      },
                      map.getTemplate(),
                      new MenuData());
              GUIManager.getInstance().openGUI(templateChoiceMenu, player);
            });
  }

  private InventoryButton WorldButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.GRASS_BLOCK)
                    .name("&3&lWorld")
                    .addLore("&7The base world this copies from.")
                    .addLore()
                    .addLore("&3Current:")
                    .addLore(
                        map.getWorld() != null ? "&f" + map.getWorld().getName() : "&7[unassigned]")
                    .addLore()
                    .addLore("&7( click to set )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              WorldChoiceMenu chooseWorld =
                  new WorldChoiceMenu(
                      "Choose World",
                      (world) -> {
                        if (world != null) {
                          map.setWorld(world);
                          MapManager.getInstance().update(map);
                        }
                        GUIManager.getInstance().openGUI(new MapsManageMenu(menuData, map), player);
                      },
                      map.getWorld(),
                      new MenuData());
              GUIManager.getInstance().openGUI(chooseWorld, player);
            });
  }

  private InventoryButton GamemodeButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.COMMAND_BLOCK)
                    .name("&3&lGamemode")
                    .addLore("&7The gamemode assigned to this map")
                    .addLore("&7to allow proper matchmaking.")
                    .addLore()
                    .addLore("&3Current:")
                    .addLore(
                        map.getGamemode() == null
                            ? "&7[unassigned]"
                            : "&f" + map.getGamemode().getDisplayName())
                    .addLore()
                    .addLore("&7( click to set )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GamemodeChoiceMenu gamemodeChoiceMenu =
                  new GamemodeChoiceMenu(
                      (gamemode) -> {
                        if (gamemode != null) {
                          map.setGamemode(gamemode);
                          MapManager.getInstance().update(map);
                        }
                        GUIManager.getInstance().openGUI(new MapsManageMenu(menuData, map), player);
                      },
                      map.getGamemode());
              GUIManager.getInstance().openGUI(gamemodeChoiceMenu, player);
            });
  }

  private InventoryButton BackButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Click to return to previous page.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new MapsMenu(menuData), player);
            });
  }
}
