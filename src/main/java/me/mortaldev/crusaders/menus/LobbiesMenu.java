package me.mortaldev.crusaders.menus;

import me.mortaldev.crusaders.menus.factories.BasicMenu;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class LobbiesMenu extends BasicMenu<Lobby> {

  public LobbiesMenu(MenuData menuData) {
    super(menuData, LobbyManager.getInstance().getLobbies());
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
    return (event) -> {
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
  public ItemStack getDataButtonDisplayStack(Lobby lobby, Player player) {
    return null;
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Lobby lobby, MenuData menuData) {
    return (event) -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new LobbyManageMenu(lobby), player);
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public Enum<? extends IDisplayName>[] getOrderOptions() {
    return MenuData.Order.values();
  }

  @Override
  public LinkedHashSet<Lobby> applyOrder(Set<Lobby> data, MenuData menuData) {
    if (menuData.getOrder() instanceof MenuData.Order order) {
      return switch (order) {
        case ALPHABET ->
            data.stream()
                .sorted(Comparator.comparing(Lobby::getId, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toCollection(LinkedHashSet::new));
      };
    }
    return new LinkedHashSet<>(data);
  }
}
