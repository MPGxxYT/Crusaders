package me.mortaldev.crusaders.menus.choice;

import java.util.function.Consumer;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.keys.DataComponentTypeKeys;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class GamemodeChoiceMenu extends InventoryGUI {

  private final Consumer<Gamemode> gamemodeConsumer;
  private final Gamemode currentGamemode;

  public GamemodeChoiceMenu(Consumer<Gamemode> gamemodeConsumer, Gamemode currentGamemode) {
    this.gamemodeConsumer = gamemodeConsumer;
    this.currentGamemode = currentGamemode;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Choose Gamemode"));
  }

  @Override
  public void decorate(Player player) {
    addButton(0, BackButton());
    addButton(11, GamemodeButton(Gamemode.CTF));
    addButton(13, GamemodeButton(Gamemode.KOTH));
    addButton(15, GamemodeButton(Gamemode.TDM));
    super.decorate(player);
  }

  public ItemStack getGamemodeStack(Gamemode gamemode) {
    return ItemStackHelper.builder(gamemode.getDisplayMaterial())
        .name(
            currentGamemode == gamemode
                ? "&3&l" + gamemode.getDisplayName()
                : "&7" + gamemode.getDisplayName())
        .addLore(currentGamemode == gamemode ? "&e[SELECTED]" : "&7( click to select )")
        .hideComponentsByKey(DataComponentTypeKeys.BEES, DataComponentTypeKeys.BLOCK_STATE)
        .addItemFlags(ItemFlag.HIDE_ATTRIBUTES)
        .build();
  }

  public InventoryButton GamemodeButton(Gamemode gamemode) {
    return new InventoryButton()
        .creator(player -> getGamemodeStack(gamemode))
        .consumer(event -> gamemodeConsumer.accept(gamemode));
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
              gamemodeConsumer.accept(null);
            });
  }
}
