package me.mortaldev.crusaders.menus.spectate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.*;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class SpectateMenu extends BasicMenu<Lobby> {

  public SpectateMenu(MenuData menuData) {
    super(
        menuData,
        Main.getInstance().getServices().lobbyManager().getLobbies().stream()
            .filter((lobby -> lobby.getMatch() != null))
            .collect(Collectors.toSet()),
        MenuConfig.disabledConfig().toBuilder()
            .enableAutoRefresh(true)
            .autoRefreshIntervalTicks(10)
            .enableFilters(true)
            .filtersSlot(5)
            .enableSearch(true)
            .searchSlot(4)
            .enableOrder(true)
            .orderSlot(3)
            .enableDirection(true)
            .directionSlot(2)
            .enablePagination(true)
            .backSlot(0)
            .nextSlot(8)
            .build());
  }

  @Override
  public BasicMenu<Lobby> getNewMenuInstance(MenuData menuData, Set<Lobby> dataSet) {
    return new SpectateMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Spectate Games";
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Lobby data, Player player) {
    return ItemStackHelper.builder(getMaterialByGamemode(data.getGamemode()))
        .name("&3&l" + data.getId())
        .addLore("&8&o" + data.getPlayers().size() + "/" + data.getGamemode().getMaxPlayers())
        .addLore("&6&l" + data.getGamemode().getDisplayName())
        .addLore("&4&l" + data.getMap().getDisplayName())
        .addLore("")
        .addLore("&7( click to spectate )")
        .build();
  }

  private Material getMaterialByGamemode(Gamemode gamemode) {
    return switch (gamemode) {
      case CTF -> Material.RED_BANNER;
      case KOTH -> Material.GOLDEN_HELMET;
      case TDM -> Material.IRON_SWORD;
    };
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Lobby data, MenuData menuData) {
    return (event) ->
        Main.getInstance()
            .getServices()
            .require(SpectatorManager.class)
            .spectateAsExternal((Player) event.getWhoClicked(), data.getMatch());
  }

  @Override
  public List<EnumFilter<Lobby, ?>> getEnumFilters() {
    return List.of(new EnumFilter<>("gamemode", "Gamemode", Gamemode.class, Lobby::getGamemode));
  }

  @Override
  public List<OrderOption<Lobby>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "gamemode",
            "Gamemode",
            Comparator.comparing(
                Lobby::getGamemode,
                Comparator.nullsLast(Comparator.comparing(Gamemode::getDisplayName)))),
        new OrderOption<>(
            "player_count",
            "Player Count",
            Comparator.comparingInt((Lobby lobby) -> lobby.getProfiles().size()).reversed()));
  }
}
