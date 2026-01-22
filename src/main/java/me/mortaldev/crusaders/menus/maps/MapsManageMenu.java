package me.mortaldev.crusaders.menus.maps;

import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.choice.GamemodeChoiceMenu;
import me.mortaldev.crusaders.menus.choice.TemplateChoiceMenu;
import me.mortaldev.crusaders.menus.choice.WorldChoiceMenu;
import me.mortaldev.crusaders.menus.classes.ClassesManageMenu;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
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

public class MapsManageMenu extends InventoryGUI {

  private final MenuData menuData;
  private final MapManager mapManager;
  private final Map map;

  public MapsManageMenu(MenuData menuData, Map map) {
    this.menuData = menuData;
    this.map = map;
    this.mapManager = Main.getInstance().getServices().require(MapManager.class);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 5 * 9, TextUtil.format("Managing: " + map.getId()));
  }

  @Override
  public void decorate(Player player) {
    addButton(0, BackButton());
    addButton(10, DisplayNameButton());
    addButton(13, GamemodeButton());
    addButton(16, WorldButton());
    addButton(28, TemplateButton());
    addButton(31, DeathFloorButton());
    super.decorate(player);
  }

  private InventoryButton DeathFloorButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BEDROCK)
                    .name("&3&lDeath Floor")
                    .addLore("&7The Y-Level which will automatically kill players.")
                    .addLore("")
                    .addLore("&3Current:&f " + map.getDeathFloor())
                    .addLore()
                    .addLore("&7( left-click to set )")
                    .addLore("&7( right-click to clear )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (event.isLeftClick()) {
                new AnvilGUI.Builder()
                    .plugin(Main.getInstance())
                    .title("Death Floor")
                    .itemLeft(
                        ItemStackHelper.builder(Material.BEDROCK)
                            .name(
                                map.getDeathFloor() == null
                                    ? " "
                                    : String.valueOf(map.getDeathFloor()))
                            .build())
                    .onClick(
                        (slot, stateSnapshot) -> {
                          if (slot == 2) {
                            String textEntry = stateSnapshot.getText();
                            textEntry = textEntry.trim();
                            String pattern = "^-?\\d+$";
                            Pattern regex = Pattern.compile(pattern);
                            Matcher matcher = regex.matcher(textEntry);
                            if (!matcher.matches() || textEntry.isBlank()) {
                              player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                              Main.playDenySound(player);
                              GUIManager.getInstance()
                                  .openGUI(new MapsManageMenu(menuData, map), player);
                              return Collections.emptyList();
                            }
                            Integer deathFloor = Integer.valueOf(textEntry);
                            map.setDeathFloor(deathFloor);
                            mapManager.update(map);
                            GUIManager.getInstance()
                                .openGUI(new MapsManageMenu(menuData, map), player);
                          }
                          return Collections.emptyList();
                        })
                    .open(player);

              } else if (event.isRightClick()) {
                map.setDeathFloor(null);
                mapManager.update(map);
                GUIManager.getInstance()
                    .openGUI(new MapsManageMenu(menuData, map), player);
              }
            });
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
                            mapManager.update(map);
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
                          mapManager.update(map);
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
                          mapManager.update(map);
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
                          mapManager.update(map);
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
