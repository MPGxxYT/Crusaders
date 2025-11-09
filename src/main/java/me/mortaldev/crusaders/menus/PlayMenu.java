package me.mortaldev.crusaders.menus;

import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import dev.lone.itemsadder.api.FontImages.TexturedInventoryWrapper;
import io.papermc.paper.registry.keys.DataComponentTypeKeys;
import java.util.ArrayList;
import java.util.List;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.IAButton;
import me.mortaldev.menuapi.ItemsAdderInventoryGUI;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class PlayMenu extends ItemsAdderInventoryGUI {

  public PlayMenu() {
    enableAutoRefresh(Main.getInstance(), 20L);
  }

  @Override
  protected Inventory createInventory() {
    return super.createInventory();
  }

  @Override
  protected Object createItemsAdderWrapper(Player player) {
    FontImageWrapper fontImageWrapper = new FontImageWrapper("crusaders:play");
    if (!fontImageWrapper.exists()) {
      player.sendMessage(":{");
    }
    TexturedInventoryWrapper inventoryWrapper =
        new TexturedInventoryWrapper(player, 54, "", 32, -48, fontImageWrapper);
    return inventoryWrapper;
  }

  @Override
  protected List<String> getHudIds(Player player) {
    return new ArrayList<>() {
      {
        add("play_gui_animated");
      }
    };
  }

  @Override
  public void decorate(Player player) {
    for (Gamemode value : Gamemode.values()) {
      addButton(GamemodeButton(value));
    }
    super.decorate(player);
  }

  private int getAnchorSlot(Gamemode gamemode) {
    return switch (gamemode) {
      case CTF -> 0;
      case TDM -> 3;
      case KOTH -> 6;
    };
  }

  private ItemStack getGamemodeStack(Gamemode gamemode) {
    int total = 0;
    for (Lobby lobby : LobbyManager.getInstance().getLobbyByGamemode(gamemode)) {
      total += lobby.getProfiles().size();
    }
    ItemStack stack =
        ItemStackHelper.builder(ItemsAdderAPI.getEmpty())
            .name("&3&l" + gamemode.getDisplayName())
            .addLore(gamemode.getDescription())
            .addLore()
            .addLore("&3  " + total + " &fPlaying")
            .addLore()
            .addLore("&7( click to play )")
            .addItemFlags(ItemFlag.HIDE_ATTRIBUTES)
            .build();
    return stack;
  }

  private IAButton GamemodeButton(Gamemode gamemode) {
    return new IAButton()
        .size(3, 6)
        .anchor(getAnchorSlot(gamemode))
        .creator(player -> getGamemodeStack(gamemode))
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              LobbyManager.getInstance().joinLobby(player, gamemode);
              player.closeInventory();
            });
  }
}
