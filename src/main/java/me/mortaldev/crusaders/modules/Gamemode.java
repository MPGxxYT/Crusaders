package me.mortaldev.crusaders.modules;

import java.util.List;

import me.mortaldev.crusaders.configs.wrappers.CTFWrapper;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.koth.KOTHMatch;
import me.mortaldev.crusaders.modules.match.tdm.TDMMatch;
import org.bukkit.Material;

public enum Gamemode implements MenuData.IDisplayName {
  CTF(
      "Capture the Flag",
      CTFWrapper.Game.maxPlayers(),
      CTFWrapper.Game.minPlayers(), // IS 2 FOR TESTING, ACTUAL VALUE IS 4
      Material.RED_BANNER,
      List.of(
          "&7Work with your team of 6 to capture",
          "&7the enemy player's flag! Score 3 times to win!")),
  KOTH(
      "King of the Hill",
      12,
      4,
      Material.GOLDEN_HELMET,
      List.of("&7Lorem ipsum dolor sit amet, consectetur adipiscing elit.")),
  TDM(
      "Team Deathmatch",
      24,
      10,
      Material.BEEHIVE,
      List.of("&7lorem ipsum dolor sit amet consectetur adipiscing elit nam suscipit."));

  private final String displayName;
  private final int maxPlayers;
  private final int minPlayers;
  private final Material displayMaterial;
  private final List<String> description;

  Gamemode(
      String displayName,
      int maxPlayers,
      int minPlayers,
      Material displayMaterial,
      List<String> description) {
    this.displayName = displayName;
    this.maxPlayers = maxPlayers;
    this.minPlayers = minPlayers;
    this.displayMaterial = displayMaterial;
    this.description = description;
  }

  public String getDisplayName() {
    return displayName;
  }

  public int getMaxPlayers() {
    return maxPlayers;
  }

  public int getMinPlayers() {
    return minPlayers;
  }

  public Material getDisplayMaterial() {
    return displayMaterial;
  }

  public List<String> getDescription() {
    return description;
  }

  public Match<?> createMatch(Lobby lobby) {
    return switch (this) {
      case CTF -> new CTFMatch(lobby);
      case KOTH -> new KOTHMatch(lobby);
      case TDM -> new TDMMatch(lobby);
    };
  }
}
