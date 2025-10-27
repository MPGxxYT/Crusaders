package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.configs.AbilitiesConfig;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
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
import me.mortaldev.crusaders.modules.animations.UltimateAnimation;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@CommandAlias("crusaders||crus")
public class CrusaderCommand extends BaseCommand {

  @Default
  public void adminMenu(Player player) {
    GUIManager.getInstance().openGUI(new AdminMenu(), player);
  }

  @Subcommand("test")
  public void test(Player player) {
    CTFPVPPhase ctfpvpPhase = new CTFPVPPhase();
    ctfpvpPhase.clearFlagDisplay(CTFTeam.RED);
    ctfpvpPhase.setFlagDisplay(player, CTFTeam.RED);
  }

  @Subcommand("lobbies")
  public void lobbies(Player player) {
    GUIManager.getInstance().openGUI(new LobbiesMenu(new MenuData()), player);
  }

  @Subcommand("forceLobby")
  @Syntax("<map>")
  @CommandCompletion("@maps @nothing")
  public void forceMap(Player player, String[] maps) {
    if (maps.length < 1) {
      player.sendMessage(TextUtil.format("&cNo map specified!"));
      return;
    }
    Optional<Map> mapOptional = MapManager.getInstance().getByID(maps[0]);
    if (mapOptional.isEmpty()) {
      player.sendMessage(TextUtil.format("&cMap by id " + maps[0] + " not found!"));
      return;
    }
    Map map = mapOptional.get();
    Lobby lobby = LobbyManager.getInstance().forceGenerateLobby(map, Gamemode.CTF);
    player.sendMessage(TextUtil.format("&eLobby created:&f " + lobby.getId()));
  }

  @Subcommand("reload")
  public void reload(CommandSender sender) {
    SidebarConfig.getInstance().reload();
    AbilitiesConfig.getInstance().reload();
    MainConfig.getInstance().reload();
    sender.sendMessage("Reloaded all configs");
  }

  @Subcommand("reload main")
  public void reloadMain(CommandSender sender) {
    MainConfig.getInstance().reload();
    sender.sendMessage("reloaded main config");
  }

  @Subcommand("reload sidebar")
  public void reloadSidebar(CommandSender sender) {
    SidebarConfig.getInstance().reload();
    sender.sendMessage("reloaded sidebar config");
  }

  @Subcommand("reload abilities")
  public void reloadAbilities(CommandSender sender) {
    AbilitiesConfig.getInstance().reload();
    sender.sendMessage("reloaded abilities config");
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
      Optional<Classes> dataOptional = ClassesManager.getInstance().getByID(args[0]);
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
      Optional<Map> mapOptional = MapManager.getInstance().getByID(maps[0]);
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
      Optional<Template> templateOptional = TemplateManager.getInstance().getByID(datas[0]);
      if (templateOptional.isEmpty()) {
        player.sendMessage(TextUtil.format("&cMap by id " + datas[0] + " not found!"));
        return;
      }
      Template template = templateOptional.get();
      GUIManager.getInstance().openGUI(new TemplateManageMenu(new MenuData(), template), player);
    }
  }
}
