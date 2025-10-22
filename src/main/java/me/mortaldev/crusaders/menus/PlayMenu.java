package me.mortaldev.crusaders.menus;

import io.papermc.paper.registry.keys.DataComponentTypeKeys;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class PlayMenu extends InventoryGUI {
  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("&3&lPlay Crusaders!"));
  }

  @Override
  public void decorate(Player player) {
    addButton(10, GamemodeButton(Gamemode.CTF));
    addButton(13, GamemodeButton(Gamemode.KOTH));
    addButton(16, GamemodeButton(Gamemode.TDM));
    super.decorate(player);
  }

  public ItemStack getGamemodeStack(Gamemode gamemode) {
    int total = 0;
    for (Lobby lobby : LobbyManager.getInstance().getLobbyByGamemode(gamemode)) {
      total += lobby.getProfiles().size();
    }
    return ItemStackHelper.builder(gamemode.getDisplayMaterial())
        .name("&3&l" + gamemode.getDisplayName())
        .addLore(gamemode.getDescription())
        .addLore()
        .addLore("&3  " + total + " &fPlaying")
        .addLore()
        .addLore("&7( click to play )")
        .hideComponentsByKey(DataComponentTypeKeys.BEES, DataComponentTypeKeys.BLOCK_STATE)
        .addItemFlags(ItemFlag.HIDE_ATTRIBUTES)
        .build();
  }

  public InventoryButton GamemodeButton(Gamemode gamemode) {
    return new InventoryButton()
        .creator(player -> getGamemodeStack(gamemode))
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              LobbyManager.getInstance().joinLobby(player, gamemode);
              player.closeInventory();
            });
  }
}
