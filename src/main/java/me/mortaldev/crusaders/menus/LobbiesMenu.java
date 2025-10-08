package me.mortaldev.crusaders.menus;

import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class LobbiesMenu extends BasicMenu<Lobby> implements BasicMenu.Identifiable {

  public LobbiesMenu(MenuData menuData) {
    super(menuData, LobbyManager.getInstance().getLobbies());
  }

  @Override
  public BasicMenu<Lobby> getNewInstance(MenuData menuData, Set<Lobby> dataSet) {
    return new LobbiesMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Lobbies";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new AdminMenu(), player);
    };
  }

  @Override
  public boolean hasCreateButton() {
    return false;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return null;
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Lobby data, Player player) {
    return LobbyManager.getInstance().getLobbyDisplayStack(data);
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Lobby data, MenuData menuData) {
    return null;
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Lobby>> getOrderOptions() {
    return List.of(
        new OrderOption<>("id", "Status", Comparator.comparing(Lobby::getStatus)),
        new OrderOption<>(
            "players",
            "Player Count",
            Comparator.comparingInt((Lobby l) -> l.getProfiles().size()).reversed()),
        new OrderOption<>("gamemode", "Gamemode", Comparator.comparing(Lobby::getGamemode)));
  }

  @Override
  public List<EnumFilter<Lobby, ?>> getEnumFilters() {
    return List.of(
        new EnumFilter<>(
            "gamemode", // Unique ID
            "Gamemode", // Display Name
            Gamemode.class, // Enum Class
            Lobby::getGamemode), // Data Extractor
        new EnumFilter<>("status", "Status", LobbyStatus.class, Lobby::getStatus));
  }

  @Override
  public String getId() {
    return "lobbies_menu"; // Just a unique ID for the menu itself, not used by sorting.
  }
}
