package me.mortaldev.crusaders.menus.lobbies;

import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class LobbiesMenu extends BasicMenu<Lobby> {

  public LobbiesMenu(MenuData menuData) {
    super(menuData, LobbyManager.getInstance().getLobbies());
  }

  @Override
  public Predicate<Lobby> getSearchPredicate(String searchQuery) {
    return lobby -> lobby.getId().contains(searchQuery);
  }

  @Override
  public boolean isDuplicate(String id) {
    return LobbyManager.getInstance().getLobbies().stream()
        .anyMatch(lobby -> lobby.getId().equals(id));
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
    return event -> {
      Player player = (Player) event.getWhoClicked();
      if (event.isLeftClick()) {
        LobbyManager.getInstance().joinLobby(player, data);
      } else if (event.isRightClick()) {
        ItemStack stack =
            ItemStackHelper.builder(LobbyManager.getInstance().getLobbyDisplayStack(data))
                .removeLastLore(2)
                .build();
        ConfirmMenu confirmMenu =
            new ConfirmMenu(
                "Kill lobby?",
                stack,
                (plr) -> {
                  LobbyManager.getInstance().closeLobby(data);
                  GUIManager.getInstance().openGUI(new LobbiesMenu(menuData), player);
                },
                (plr) -> GUIManager.getInstance().openGUI(new LobbiesMenu(menuData), player));
        GUIManager.getInstance().openGUI(confirmMenu, player);
      }
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Lobby>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "status",
            "Status",
            Comparator.comparing(
                Lobby::getStatus, Comparator.nullsLast(Comparator.naturalOrder()))),
        new OrderOption<>(
            "player_count",
            "Player Count",
            Comparator.comparingInt((Lobby l) -> l.getProfiles().size()).reversed()),
        new OrderOption<>(
            "gamemode",
            "Gamemode",
            Comparator.comparing(
                Lobby::getGamemode,
                Comparator.nullsLast(Comparator.comparing(Gamemode::getDisplayName)))));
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
}
