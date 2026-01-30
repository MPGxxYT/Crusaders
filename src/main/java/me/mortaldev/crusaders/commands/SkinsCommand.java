package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.skins.SkinCollectionMenu;
import me.mortaldev.crusaders.menus.skins.SkinsAdminMenu;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.skins.PlayerSkinData;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.Player;

@CommandAlias("skins")
public class SkinsCommand extends BaseCommand {
  
  private final SkinRegistry skinRegistry;
  private final ProfileManager profileManager;

  public SkinsCommand(SkinRegistry skinRegistry, ProfileManager profileManager) {
    this.skinRegistry = skinRegistry;
    this.profileManager = profileManager;
  }

  @Default
  public void openSkins(Player player) {
    GUIManager.getInstance().openGUI(new SkinCollectionMenu(new MenuData(), player), player);
  }

  @Subcommand("give")
  public void giveSkin(Player player, String skinId) {
    Skin skin = skinRegistry.get(skinId);
    if (skin == null) {
      player.sendMessage(TextUtil.format("&cSkin '" + skinId + "' not found."));
      player.sendMessage(TextUtil.format("&7Available skins: " + String.join(", ", skinRegistry.getAllIds())));
      return;
    }

    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cProfile not found."));
      return;
    }

    PlayerSkinData skinData = profile.getSkinData();
    if (skinData.ownsSkin(skinId)) {
      player.sendMessage(TextUtil.format("&cYou already own this skin."));
      return;
    }

    skinData.addSkin(skinId);
    profileManager.update(profile);
    player.sendMessage(TextUtil.format("&aYou received the &f" + skin.getDisplayName() + " &askin!"));
  }

  @Subcommand("list")
  public void listSkins(Player player) {
    player.sendMessage(TextUtil.format("&3Available Skins:"));
    for (GearType type : GearType.values()) {
      var skins = skinRegistry.getByType(type);
      if (!skins.isEmpty()) {
        StringBuilder sb = new StringBuilder();
        sb.append("&7").append(type.getDisplayName()).append(": ");
        for (int i = 0; i < skins.size(); i++) {
          if (i > 0) sb.append(", ");
          sb.append("&f").append(skins.get(i).getId());
        }
        player.sendMessage(TextUtil.format(sb.toString()));
      }
    }
  }

  @Subcommand("owned")
  public void ownedSkins(Player player) {
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cProfile not found."));
      return;
    }

    PlayerSkinData skinData = profile.getSkinData();
    var owned = skinData.getOwnedSkins();

    if (owned.isEmpty()) {
      player.sendMessage(TextUtil.format("&7You don't own any skins yet."));
      player.sendMessage(TextUtil.format("&7Use &f/skins give <id> &7to get a skin."));
      return;
    }

    player.sendMessage(TextUtil.format("&3Your Skins:"));
    for (Skin skin : owned) {
      String equipped = skinData.getEquippedSkin(skin.getGearType());
      boolean isEquipped = skin.getId().equals(equipped);
      String status = isEquipped ? " &a(equipped)" : "";
      player.sendMessage(TextUtil.format("&7- &f" + skin.getDisplayName() + " &7(" + skin.getGearType().getDisplayName() + ")" + status));
    }
  }

  @Subcommand("register")
  @CommandPermission("crusaders.admin")
  public void registerSkin(Player player, String id, GearType gearType, String customStackId) {
    if (skinRegistry.exists(id)) {
      player.sendMessage(TextUtil.format("&cSkin '" + id + "' is already registered."));
      return;
    }

    // Use ID as display name by default (can be edited later)
    String displayName = id.replace("_", " ");
    displayName = displayName.substring(0, 1).toUpperCase() + displayName.substring(1);

    Skin skin = new Skin(id, displayName, gearType, customStackId);
    skinRegistry.add(skin);

    player.sendMessage(TextUtil.format("&aRegistered skin '&f" + id + "&a' (" + gearType.getDisplayName() + ")"));
    player.sendMessage(TextUtil.format("&7CustomStack ID: &f" + customStackId));
  }

  @Subcommand("unregister")
  @CommandPermission("crusaders.admin")
  public void unregisterSkin(Player player, String id) {
    if (!skinRegistry.exists(id)) {
      player.sendMessage(TextUtil.format("&cSkin '" + id + "' is not registered."));
      player.sendMessage(TextUtil.format("&7Available skins: " + String.join(", ", skinRegistry.getAllIds())));
      return;
    }
    skinRegistry.remove(skinRegistry.get(id));
    player.sendMessage(TextUtil.format("&aUnregistered skin '&f" + id + "&a'."));
  }

  @Subcommand("admin")
  @CommandPermission("crusaders.admin")
  public void openAdmin(Player player) {
    GUIManager.getInstance().openGUI(new SkinsAdminMenu(new MenuData()), player);
  }
}
