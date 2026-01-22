package me.mortaldev.crusaders.menus.maps;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class MapsMenu extends BasicMenu<Map> {
  private final MapManager mapManager;

  public MapsMenu(MenuData menuData) {
    super(menuData, Main.getInstance().getServices().require(MapManager.class).getSet());
    this.mapManager = Main.getInstance().getServices().require(MapManager.class);
  }

  @Override
  public BasicMenu<Map> getNewMenuInstance(MenuData menuData, Set<Map> dataSet) {
    return new MapsMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Maps";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return (event) ->
        GUIManager.getInstance().openGUI(new AdminMenu(), (Player) event.getWhoClicked());
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {
      Map map = Map.create(textEntry);
      mapManager.add(map);
      menuData.reset();
      GUIManager.getInstance()
          .openGUI(new MapsManageMenu(menuData, map), (Player) event.getWhoClicked());
    };
  }

  @Override
  public boolean isDuplicate(String id) {
    return mapManager.getSet().stream()
        .anyMatch(map -> map.getId().equalsIgnoreCase(id));
  }

  @Override
  public Predicate<Map> getSearchPredicate(String searchQuery) {
    return map -> map.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Map data, Player player) {
    return mapManager.getMapItemStack(data);
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Map data, MenuData menuData) {
    return (event) -> {
      Player player = (Player) event.getWhoClicked();
      if (event.isLeftClick()) {
        GUIManager.getInstance().openGUI(new MapsManageMenu(menuData, data), player);
      } else if (event.isRightClick()) {
        ItemStack mapItemStack = mapManager.getMapItemStack(data);
        mapItemStack = ItemStackHelper.builder(mapItemStack).removeLastLore(2).build();
        ConfirmMenu confirmMenu =
            new ConfirmMenu(
                "&7Delete " + data.getId() + "?",
                mapItemStack,
                (p2) -> {
                  mapManager.remove(data);
                  menuData.reset();
                  GUIManager.getInstance().openGUI(new MapsMenu(menuData), player);
                },
                (p2) -> {
                  GUIManager.getInstance().openGUI(new MapsMenu(menuData), player);
                });
        GUIManager.getInstance().openGUI(confirmMenu, player);
      }
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Map>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(Map::getDisplayName, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>(
            "gamemode",
            "Gamemode",
            Comparator.comparing(
                Map::getGamemode,
                Comparator.nullsLast(Comparator.comparing(Gamemode::getDisplayName)))),
        new OrderOption<>(
            "rating",
            "Rating",
            Comparator.comparingDouble((Map map) -> map.getRatings().getAverageRating())
                .reversed()));
  }

  @Override
  public List<EnumFilter<Map, ?>> getEnumFilters() {
    return List.of(new EnumFilter<>("gamemode", "Gamemode", Gamemode.class, Map::getGamemode));
  }
}
