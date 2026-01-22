package me.mortaldev.crusaders.menus.lobbies;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.destroystokyo.paper.MaterialTags;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.QuickSelectionMenu;
import me.mortaldev.crusaders.menus.basicmenu.*;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class LobbiesMenu extends BasicMenu<Lobby> {
  private final LobbyManager lobbyManager;

  public LobbiesMenu(MenuData menuData) {
    super(
        menuData,
        Main.getInstance().getServices().lobbyManager().getLobbies(),
        MenuConfig.defaultConfig().toBuilder()
            .enableAutoRefresh(true)
            .autoRefreshIntervalTicks(20L)
            .build());
    this.lobbyManager = Main.getInstance().getServices().lobbyManager();
  }

  @Override
  public Predicate<Lobby> getSearchPredicate(String searchQuery) {
    return lobby -> lobby.getId().contains(searchQuery);
  }

  @Override
  public boolean isDuplicate(String id) {
    return lobbyManager.getLobbies().stream().anyMatch(lobby -> lobby.getId().equals(id));
  }

  @Override
  public BasicMenu<Lobby> getNewMenuInstance(MenuData menuData, Set<Lobby> dataSet) {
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
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {
      MapManager mapManager = Main.getInstance().getServices().get(MapManager.class).orElseThrow();
      QuickSelectionMenu.builder(Arrays.stream(Gamemode.values()).toList())
          .title("Select Gamemode")
          .toItemStack(
              gamemode ->
                  ItemStackHelper.builder(gamemode.getDisplayMaterial())
                      .name(gamemode.getDisplayName())
                      .addLore("&7" + gamemode.getDescription())
                      .build())
          .onSelect(
              (gamemode, player) ->
                  QuickSelectionMenu.builder(mapManager.getByGamemode(gamemode))
                      .title("Select Map")
                      .toItemStack(
                          map -> {
                            ArrayList<Material> dyes =
                                new ArrayList<>(MaterialTags.DYES.getValues());
                            int nextInt = new Random().nextInt(dyes.size());
                            return ItemStack.of(dyes.get(nextInt));
                          })
                      .onSelect(
                          (map, player1) -> {
                            Lobby lobby = lobbyManager.forceGenerateLobby(map, gamemode);
                            lobby.join(player1);
                          })
                      .open(player))
          .returnTo((player) -> {})
          .build();
    };
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Lobby data, Player player) {
    return lobbyManager.getLobbyDisplayStack(data);
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Lobby data, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      if (event.isLeftClick()) {
        lobbyManager.joinLobby(player, data);
      } else if (event.isRightClick()) {
        ItemStack stack =
            ItemStackHelper.builder(lobbyManager.getLobbyDisplayStack(data))
                .removeLastLore(2)
                .build();
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Kill lobby?")
                .centerItem(stack)
                .confirm(
                    plr -> {
                      lobbyManager.closeLobby(data);
                      GUIManager.getInstance().openGUI(new LobbiesMenu(menuData), player);
                    })
                .cancel(plr -> GUIManager.getInstance().openGUI(new LobbiesMenu(menuData), player))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, player);
      }
    };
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
