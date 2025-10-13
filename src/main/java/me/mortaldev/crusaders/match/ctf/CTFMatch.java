package me.mortaldev.crusaders.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.IMatchPhase;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.template.Template;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.*;
import java.util.stream.Collectors;

public class CTFMatch implements IMatch {

  private final Lobby lobby;
  private final List<IMatchPhase> phases = new ArrayList<>();
  private IMatchPhase currentPhase;
  private int currentPhaseIndex = -1;
  private final HashMap<UUID, CTFTeam> teams = new HashMap<>();

  public CTFMatch(Lobby lobby) {
    this.lobby = lobby;
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase());
  }

  @Override
  public void start() {
    if (phases.isEmpty()) {
      System.out.println("Cannot start a match with no phases.");
      LobbyManager.getInstance().killLobby(lobby);
      return;
    }
    sortTeams();
    // Apply tab, name & chat colors
    lobby.getPlayers().forEach(this::equipClass);

    nextPhase();
  }

  /**
   * Removes all active passives and abilities from a player, cleaning up any effects.
   *
   * @param player The player to clean up.
   */
  public void clearPlayerEffects(Player player) {
    Classes classes = getClass(player);
    if (classes == null) return;
    for (Ability ability : classes.getAbilities()) {
      ability.remove(getLobby(), player);
    }
    for (Passive passive : classes.getPassives()) {
      passive.remove(getLobby(), player);
    }
  }

  public void spawn(Player player) {
    CTFTeam team = teams.get(player.getUniqueId());
    Template template = lobby.getMap().getTemplate();
    World world = lobby.getWorld();
    player.teleport(template.getPoint(team.getName().toLowerCase() + "Spawn", world).getLocation());
  }

  public void sortTeams() {
    List<Player> players = new ArrayList<>(lobby.getPlayers());
    Collections.shuffle(players);

    int numTeams = 2;
    HashMap<UUID, CTFTeam> newTeams = new HashMap<>();
    CTFTeam redTeam = CTFTeam.RED;
    CTFTeam blueTeam = CTFTeam.BLUE;

    for (int i = 0; i < players.size(); i++) {
      UUID playerUUID = players.get(i).getUniqueId();
      if (i % numTeams == 0) {
        newTeams.put(playerUUID, redTeam);
      } else {
        newTeams.put(playerUUID, blueTeam);
      }
    }
    this.teams.putAll(newTeams);
  }

  public CTFTeam getPlayerTeam(Player player) {
    return teams.get(player.getUniqueId());
  }

  public Set<Player> getTeam(CTFTeam ctfTeam) {
    return teams.entrySet().stream()
        .filter(entry -> entry.getValue() == ctfTeam)
        .map(entry -> Bukkit.getPlayer(entry.getKey()))
        .collect(Collectors.toSet());
  }

  public void equipClass(Player player) {
    player.closeInventory();
    player.getInventory().clear();
    Classes classes = getClass(player);
    CTFTeam ctfTeam = teams.get(player.getUniqueId());
    if (classes == null) return;
    int i = 0;
    for (LoadoutItem loadoutItem : classes.getLoadout()) {
      ItemStack itemStack = loadoutItem.getAdjustedStack();
      Material type = itemStack.getType();
      EquipmentSlot equipmentSlot = type.getEquipmentSlot();
      if (equipmentSlot == EquipmentSlot.HAND || equipmentSlot == EquipmentSlot.OFF_HAND) {
        player.getInventory().setItem(i, itemStack);
        i++;
      } else {
        if (Tag.ITEMS_DYEABLE.isTagged(type)) {
          itemStack.editMeta(
              meta -> {
                if (!(meta instanceof LeatherArmorMeta armorMeta)) {
                  return;
                }
                armorMeta.setColor(ctfTeam.getColor());
              });
        }
        player.getInventory().setItem(equipmentSlot, itemStack);
      }
    }
    for (Ability ability : classes.getAbilities()) {
      ability.apply(getLobby(), player);
      LoadoutItem loadoutItem = ability.getLoadoutItem();
      if (loadoutItem == null) {
        continue;
      }
      player.getInventory().setItem(i, loadoutItem.getAdjustedStack());
      i++;
    }
    classes.getPassives().forEach(passive -> passive.apply(getLobby(), player));
    if (!(getCurrentPhase() instanceof CTFPVPPhase)) {
      player.getInventory().setItem(i, getTeamBlocks(classes, ctfTeam));
    }
  }

  public ItemStack getTeamBlocks(Classes classes, CTFTeam team) {
    // classes will be used in the future for block adjustments (some classes get more)
    ItemStack itemStack = new ItemStack(team.getBlockMaterial());
    itemStack.setAmount(10);
    return itemStack;
  }

  private static Classes getClass(Player player) {
    Profile profile =
        ProfileManager.getInstance()
            .getByID(player.getUniqueId().toString())
            .orElse(Profile.create(player.getUniqueId().toString()));
    ProfileManager.getInstance().add(profile);
    Optional<Classes> optionalClasses =
        ClassesManager.getInstance().getByID(profile.getClassesID());
    if (optionalClasses.isEmpty()) {
      Optional<Classes> first = ClassesManager.getInstance().getSet().stream().findFirst();
      if (first.isEmpty()) {
        Main.warn(
            "No classes found in ClassesManager. Cannot equip class for player "
                + player.getName());
        return null;
      }
      profile.setClassesID(first.get().getId());
      ProfileManager.getInstance().update(profile);
      optionalClasses = first;
    }
    return optionalClasses.get();
  }

  @Override
  public void end() {
    if (currentPhase != null) {
      currentPhase.end(this);
      currentPhase = null;
    }
    lobby.getPlayers().forEach( player -> {
      clearPlayerEffects(player);
      player.closeInventory();
      player.getInventory().clear();
    });
    // disable scoring, damage, announce winner, give coins, ect
    System.out.println("Match has ended for lobby: " + lobby.getId());
  }

  @Override
  public void addPhase(IMatchPhase phase) {
    phases.add(phase);
  }

  @Override
  public void removePhase(IMatchPhase phase) {
    phases.remove(phase);
  }

  @Override
  public void nextPhase() {
    if (currentPhase != null) {
      currentPhase.end(this);
    }

    currentPhaseIndex++;
    if (currentPhaseIndex < phases.size()) {
      setCurrentPhase(phases.get(currentPhaseIndex));
      currentPhase.start(this);
    } else {
      end();
    }
  }

  @Override
  public IMatchPhase getCurrentPhase() {
    return currentPhase;
  }

  @Override
  public void setCurrentPhase(IMatchPhase phase) {
    this.currentPhase = phase;
  }

  public Lobby getLobby() {
    return lobby;
  }

  public List<IMatchPhase> getPhases() {
    return phases;
  }

  public int getCurrentPhaseIndex() {
    return currentPhaseIndex;
  }

  public HashMap<UUID, CTFTeam> getTeams() {
    return teams;
  }
}
