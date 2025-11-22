package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import dev.lone.itemsadder.api.FontImages.TexturedInventoryWrapper;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.FlagComponentConfig;
import me.mortaldev.crusaders.listeners.ItemsAdderListener;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.UltimateComponent;
import me.mortaldev.crusaders.modules.match.components.flag.FlagAnimator;
import me.mortaldev.crusaders.modules.match.components.flag.FlagCarrier;
import me.mortaldev.crusaders.modules.match.components.flag.FlagObject;
import me.mortaldev.crusaders.modules.match.core.IMatchComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Optional;

@CommandAlias("test")
@CommandPermission("crusaders.admin")
public class TestCommand extends BaseCommand {

  @Subcommand("forceUltimate")
  public void spawnUltimate(Player player) {
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }
    Match<?> match = lobby.getMatch();
    if (match == null) {
      return;
    }
    Optional<UltimateComponent<?>> ultimateComponent = match.getContext().getComponent("ultimate");
    if (ultimateComponent.isEmpty()) {
      return;
    }
    ultimateComponent.get().spawnUltimate();
  }

  @Subcommand("flag")
  public void flag(Player player) {
    FlagComponentConfig config = FlagComponentConfig.getInstance();
    FlagAnimator animator = new FlagAnimator(config);
    FlagObject<CTFTeam> flag =
        new FlagObject<>(CTFTeam.BLUE, player.getLocation(), player.getWorld(), config);
    flag.pickup(new FlagCarrier(player, config), animator);
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(Main.getInstance(), () -> flag.cleanup(animator), 10 * 20);
  }

  @Subcommand("reload")
  public void reload(Player player, String[] args) {
    Bukkit.dispatchCommand(player, "iareload");
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              Bukkit.dispatchCommand(player, "iazip");
              if (args != null && args.length > 0) {
                Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                        Main.getInstance(),
                        () -> {
                          Bukkit.dispatchCommand(player, "test gui " + args[0]);
                        },
                        20);
              }
            },
            20);
  }

  @Subcommand("gui")
  public void test(Player player, String[] args) {
    if (args == null) {
      return;
    }

    // ========== GUI Loading ==========
    if (!ItemsAdderListener.isItemsAdderLoaded()) {
      player.sendMessage(
          "§cError: ItemsAdder data is still loading. Please try again in a moment.");
      return;
    }
    String namespacedID = args[0];
    FontImageWrapper fontImageWrapper = new FontImageWrapper(namespacedID);
    if (!fontImageWrapper.exists()) {
      player.sendMessage(":{");
    }
    TexturedInventoryWrapper inventoryWrapper =
        new TexturedInventoryWrapper(null, 54, "", 32, -48, fontImageWrapper);
    inventoryWrapper.showInventory(player);
  }

  @Subcommand("menu")
  public void testMenu(Player player) {
    // ========== Using the clean class-based pattern ==========
    // This is the recommended way - just like regular menus!
    if (!ItemsAdderListener.isItemsAdderLoaded()) {
      player.sendMessage(
          "§cError: ItemsAdder data is still loading. Please try again in a moment.");
      return;
    }
    GUIManager.getInstance().openGUI(new PlayMenu(), player);
  }
}
