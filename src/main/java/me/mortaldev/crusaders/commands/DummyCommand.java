package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import co.aikar.commands.annotation.Syntax;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.dummy.DummyEntityMenu;
import me.mortaldev.crusaders.modules.dummy.DummyEntity;
import me.mortaldev.crusaders.modules.dummy.DummyEntityManager;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.Player;

/**
 * Command for managing dummy entities used for testing combat attributes.
 */
@CommandAlias("dummy")
@CommandPermission("crusaders.admin")
public class DummyCommand extends BaseCommand {

  @Default
  @Description("Shows dummy command help")
  public void onDefault(Player player) {
    player.sendMessage(TextUtil.format("&6&lDummy Commands:"));
    player.sendMessage(TextUtil.format("&e/dummy spawn <id> &7- Spawn a new dummy"));
    player.sendMessage(TextUtil.format("&e/dummy despawn <id> &7- Remove a dummy"));
    player.sendMessage(TextUtil.format("&e/dummy despawnall &7- Remove all dummies"));
    player.sendMessage(TextUtil.format("&e/dummy edit <id> &7- Open dummy edit menu"));
    player.sendMessage(TextUtil.format("&e/dummy list &7- List all active dummies"));
    player.sendMessage(TextUtil.format("&e/dummy tp <id> &7- Teleport to a dummy"));
  }

  @Subcommand("spawn")
  @Description("Spawns a new dummy entity at your location")
  @Syntax("<id>")
  public void onSpawn(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    if (manager.exists(id)) {
      player.sendMessage(TextUtil.format("&cA dummy with ID '" + id + "' already exists!"));
      Main.playDenySound(player);
      return;
    }

    DummyEntity dummy = manager.spawn(id, player.getLocation(), player.getUniqueId());
    if (dummy != null) {
      player.sendMessage(TextUtil.format("&aSpawned dummy '&f" + id + "&a' at your location."));
      player.sendMessage(TextUtil.format("&7Right-click to edit equipment and class."));
      Main.playAcceptSound(player);
    } else {
      player.sendMessage(TextUtil.format("&cFailed to spawn dummy."));
      Main.playDenySound(player);
    }
  }

  @Subcommand("despawn|remove")
  @Description("Despawns and removes a dummy entity")
  @Syntax("<id>")
  @CommandCompletion("@dummies")
  public void onDespawn(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    if (manager.despawn(id)) {
      player.sendMessage(TextUtil.format("&aDespawned dummy '&f" + id + "&a'."));
      Main.playAcceptSound(player);
    } else {
      player.sendMessage(TextUtil.format("&cNo dummy found with ID '" + id + "'."));
      Main.playDenySound(player);
    }
  }

  @Subcommand("despawnall|removeall|clear")
  @Description("Despawns all dummy entities")
  public void onDespawnAll(Player player) {
    DummyEntityManager manager = DummyEntityManager.getInstance();
    int count = manager.getAll().size();

    if (count == 0) {
      player.sendMessage(TextUtil.format("&cNo dummies to despawn."));
      Main.playDenySound(player);
      return;
    }

    manager.despawnAll();
    player.sendMessage(TextUtil.format("&aDespawned &f" + count + "&a dummy(s)."));
    Main.playAcceptSound(player);
  }

  @Subcommand("edit|menu")
  @Description("Opens the edit menu for a dummy")
  @Syntax("<id>")
  @CommandCompletion("@dummies")
  public void onEdit(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    manager.getById(id).ifPresentOrElse(
        dummy -> {
          GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
        },
        () -> {
          player.sendMessage(TextUtil.format("&cNo dummy found with ID '" + id + "'."));
          Main.playDenySound(player);
        }
    );
  }

  @Subcommand("list")
  @Description("Lists all active dummy entities")
  public void onList(Player player) {
    DummyEntityManager manager = DummyEntityManager.getInstance();
    var dummies = manager.getAll();

    if (dummies.isEmpty()) {
      player.sendMessage(TextUtil.format("&cNo active dummies."));
      return;
    }

    player.sendMessage(TextUtil.format("&6&lActive Dummies (&f" + dummies.size() + "&6):"));
    for (DummyEntity dummy : dummies) {
      String className = dummy.getEquippedClass() != null
          ? dummy.getEquippedClass().getName()
          : "None";
      player.sendMessage(TextUtil.format("&e- &f" + dummy.getId() + " &7(Class: " + className + ")"));
    }
  }

  @Subcommand("tp|teleport")
  @Description("Teleports you to a dummy entity")
  @Syntax("<id>")
  @CommandCompletion("@dummies")
  public void onTeleport(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    manager.getById(id).ifPresentOrElse(
        dummy -> {
          var entity = dummy.getEntity();
          if (entity != null) {
            player.teleport(entity.getLocation());
            player.sendMessage(TextUtil.format("&aTeleported to dummy '&f" + id + "&a'."));
            Main.playAcceptSound(player);
          } else {
            player.sendMessage(TextUtil.format("&cDummy entity not found in world."));
            Main.playDenySound(player);
          }
        },
        () -> {
          player.sendMessage(TextUtil.format("&cNo dummy found with ID '" + id + "'."));
          Main.playDenySound(player);
        }
    );
  }

  @Subcommand("heal")
  @Description("Heals a dummy to full health")
  @Syntax("<id>")
  @CommandCompletion("@dummies")
  public void onHeal(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    manager.getById(id).ifPresentOrElse(
        dummy -> {
          var entity = dummy.getEntity();
          if (entity != null) {
            entity.setHealth(dummy.getMaxHealth());
            dummy.updateHologram();
            player.sendMessage(TextUtil.format("&aHealed dummy '&f" + id + "&a' to full health."));
            Main.playAcceptSound(player);
          } else {
            player.sendMessage(TextUtil.format("&cDummy entity not found in world."));
            Main.playDenySound(player);
          }
        },
        () -> {
          player.sendMessage(TextUtil.format("&cNo dummy found with ID '" + id + "'."));
          Main.playDenySound(player);
        }
    );
  }

  @Subcommand("reset")
  @Description("Resets a dummy's damage statistics")
  @Syntax("<id>")
  @CommandCompletion("@dummies")
  public void onReset(Player player, String id) {
    DummyEntityManager manager = DummyEntityManager.getInstance();

    manager.getById(id).ifPresentOrElse(
        dummy -> {
          dummy.resetDamageStats();
          player.sendMessage(TextUtil.format("&aReset damage stats for dummy '&f" + id + "&a'."));
          Main.playAcceptSound(player);
        },
        () -> {
          player.sendMessage(TextUtil.format("&cNo dummy found with ID '" + id + "'."));
          Main.playDenySound(player);
        }
    );
  }
}
