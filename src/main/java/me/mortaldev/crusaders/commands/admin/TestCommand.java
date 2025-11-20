package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import dev.lone.itemsadder.api.FontImages.TexturedInventoryWrapper;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.FlagComponentConfig;
import me.mortaldev.crusaders.listeners.ItemsAdderListener;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.match.components.flag.FlagAnimator;
import me.mortaldev.crusaders.modules.match.components.flag.FlagCarrier;
import me.mortaldev.crusaders.modules.match.components.flag.FlagObject;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

@CommandAlias("test")
@CommandPermission("crusaders.admin")
public class TestCommand extends BaseCommand {

  @Subcommand("holo")
  @Syntax("<string> <scale>")
  @CommandCompletion("@nothing")
  public void holo(Player player, String image, Float scale) {
    if (image == null) {
      return;
    }
    if (scale == null) {
      return;
    }
    FontImageWrapper fontImage = new FontImageWrapper(ItemsAdderAPI.NAMESPACE+":"+image);
    if (!fontImage.exists()) {
      return;
    }
    Block targetBlockExact = player.getTargetBlockExact(20);
    if (targetBlockExact == null) {
      return;
    }
    TextDisplay display =
        (TextDisplay)
            player.getWorld().spawnEntity(targetBlockExact.getLocation().toCenterLocation().clone().add(0, 1, 0), EntityType.TEXT_DISPLAY);
    display.text(Component.text(fontImage.getString()));
    display.setBillboard(Display.Billboard.VERTICAL);
    display.setShadowed(false);
    display.setDefaultBackground(false);
    display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
    display.setTransformation(new Transformation(
        new Vector3f(0, 0, 0),
        new AxisAngle4f(),
        new Vector3f(scale, scale, scale),
        new AxisAngle4f()
    ));
    player.sendMessage("spawned");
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
