package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import me.mortaldev.AbstractConfig;
import me.mortaldev.config2.ConfigManager;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.*;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.classes.ClassesManageMenu;
import me.mortaldev.crusaders.menus.classes.ClassesMenu;
import me.mortaldev.crusaders.menus.lobbies.LobbiesMenu;
import me.mortaldev.crusaders.menus.maps.MapsManageMenu;
import me.mortaldev.crusaders.menus.maps.MapsMenu;
import me.mortaldev.crusaders.menus.template.TemplateManageMenu;
import me.mortaldev.crusaders.menus.template.TemplatesMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandAlias("crusaders||crus")
@CommandPermission("crusaders.admin")
public class CrusaderCommand extends BaseCommand {

  private final LobbyManager lobbyManager;
  private final MapManager mapManager;
  private final ClassesManager classesManager;
  private final TemplateManager templateManager;

  public CrusaderCommand(
      LobbyManager lobbyManager, MapManager mapManager, ClassesManager classesManager, TemplateManager templateManager) {
    this.lobbyManager = lobbyManager;
    this.mapManager = mapManager;
    this.classesManager = classesManager;
    this.templateManager = templateManager;
  }

  @Default
  public void adminMenu(Player player) {
    GUIManager.getInstance().openGUI(new AdminMenu(), player);
  }

  @Subcommand("lobbies")
  public void lobbies(Player player) {
    GUIManager.getInstance().openGUI(new LobbiesMenu(new MenuData()), player);
  }

  @Subcommand("startMatch")
  @CommandCompletion("@nothing")
  @Description("Force starts your match when in the lobby.")
  public void startMatch(Player player) {
    Lobby lobby = lobbyManager.getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }
    if (lobby.getMatch() != null) {
      return;
    }
    lobby.startMatch();
  }

  @Subcommand("nextPhase")
  @CommandCompletion("@nothing")
  @Description("Ends the current phase and starts the next phase of your current lobby.")
  public void nextPhase(Player player) {
    Lobby lobby = lobbyManager.getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }
    if (lobby.getMatch() == null) {
      return;
    }
    lobby.getMatch().nextPhase();
  }

  @Subcommand("forceLobby")
  @Syntax("<map>")
  @CommandCompletion("@maps @nothing")
  public void forceMap(Player player, String[] maps) {
    if (maps.length < 1) {
      player.sendMessage(TextUtil.format("&cNo map specified!"));
      return;
    }
    Optional<Map> mapOptional = mapManager.getByID(maps[0]);
    if (mapOptional.isEmpty()) {
      player.sendMessage(TextUtil.format("&cMap by id " + maps[0] + " not found!"));
      return;
    }
    Map map = mapOptional.get();
    Lobby lobby = lobbyManager.forceGenerateLobby(map, Gamemode.CTF);
    player.sendMessage(TextUtil.format("&eLobby created:&f " + lobby.getId()));
  }

  @Subcommand("reload")
  @CommandCompletion("@configs @nothing")
  public void reload(CommandSender sender, String config) {
    if (config == null || config.isBlank() || config.equalsIgnoreCase("all")) {
      ConfigManager.getInstance().reloadAll();
      reloadAllWrappers();
      sender.sendMessage("Reloaded all configs");
      return;
    }
    try {
      ConfigManager.getInstance().reload(config);
      reloadWrapper(config);
      sender.sendMessage("Reloaded config: " + config);
    } catch (Exception ignore) {
      sender.sendMessage("Failed to reload config: " + config);
    }
  }

  private void reloadAllWrappers() {
    AbilitiesWrapper.reload();
    PassivesWrapper.reload();
    UltimatesWrapper.reload();
    PhaseWrapper.reload();
    SidebarWrapper.reload();
  }

  private void reloadWrapper(String configName) {
    switch (configName.toLowerCase()) {
      case "abilities" -> AbilitiesWrapper.reload();
      case "passives" -> PassivesWrapper.reload();
      case "ultimates" -> UltimatesWrapper.reload();
      case "phase" -> PhaseWrapper.reload();
      case "sidebar" -> SidebarWrapper.reload();
    }
  }

  @Subcommand("debug")
  public void debug(CommandSender sender) {
    boolean b = Main.toggleDebug();
    sender.sendMessage("Debug " + (b ? "enabled" : "disabled"));
  }

  @Subcommand("clear entities")
  public void clearEntities(CommandSender sender) {
    AtomicInteger count = new AtomicInteger();
    Bukkit.getWorlds().stream()
        .map(World::getEntities)
        .forEach(
            entities ->
                entities.forEach(
                    entity -> {
                      if (!(entity instanceof Player)) {
                        count.getAndIncrement();
                        entity.remove();
                      }
                    }));
    sender.sendMessage(
        TextUtil.format("Cleared all non-player entities. &7(" + count.get() + " Entities)"));
  }

  @Subcommand("classes")
  class ClassesSubcommand extends BaseCommand {

    @Default
    public void classes(Player player) {
      GUIManager.getInstance().openGUI(new ClassesMenu(new MenuData()), player);
    }

    @Subcommand("edit")
    @Syntax("<class>")
    @CommandCompletion("@classes @nothing")
    public void edit(Player player, String[] args) {
      if (args.length < 1) {
        player.sendMessage(TextUtil.format("&cNo class specified!"));
        return;
      }
      Optional<Classes> dataOptional = classesManager.getByID(args[0]);
      if (dataOptional.isEmpty()) {
        player.sendMessage(TextUtil.format("&cClass by id " + args[0] + " not found!"));
        return;
      }
      Classes data = dataOptional.get();
      GUIManager.getInstance().openGUI(new ClassesManageMenu(new MenuData(), data), player);
    }
  }

  @Subcommand("map")
  class MapSubcommand extends BaseCommand {

    @Default
    public void maps(Player player) {
      GUIManager.getInstance().openGUI(new MapsMenu(new MenuData()), player);
    }

    @Subcommand("edit")
    @Syntax("<map>")
    @CommandCompletion("@maps @nothing")
    public void edit(Player player, String[] maps) {
      if (maps.length < 1) {
        player.sendMessage(TextUtil.format("&cNo map specified!"));
        return;
      }
      Optional<Map> mapOptional = mapManager.getByID(maps[0]);
      if (mapOptional.isEmpty()) {
        player.sendMessage(TextUtil.format("&cMap by id " + maps[0] + " not found!"));
        return;
      }
      Map map = mapOptional.get();
      GUIManager.getInstance().openGUI(new MapsManageMenu(new MenuData(), map), player);
    }
  }

  @Subcommand("template")
  class TemplateSubcommand extends BaseCommand {
    @Default
    public void template(Player player) {
      GUIManager.getInstance().openGUI(new TemplatesMenu(new MenuData()), player);
    }

    @Subcommand("edit")
    @Syntax("<template>")
    @CommandCompletion("@templates @nothing")
    public void edit(Player player, String[] datas) {
      if (datas.length < 1) {
        player.sendMessage(TextUtil.format("&cNo template specified!"));
        return;
      }
      Optional<Template> templateOptional = templateManager.getByID(datas[0]);
      if (templateOptional.isEmpty()) {
        player.sendMessage(TextUtil.format("&cMap by id " + datas[0] + " not found!"));
        return;
      }
      Template template = templateOptional.get();
      GUIManager.getInstance().openGUI(new TemplateManageMenu(new MenuData(), template), player);
    }
  }
}
