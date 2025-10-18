package me.mortaldev.crusaders.match.ctf;

import java.util.*;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.match.AbstractMatch;
import me.mortaldev.crusaders.match.IMatchPhase;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.template.Template;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

public class CTFMatch extends AbstractMatch<CTFMatch> {

  private final List<IMatchPhase<CTFMatch>> phases = new ArrayList<>();
  private IMatchPhase<CTFMatch> currentPhase;
  private int currentPhaseIndex = -1;
  private final HashMap<UUID, CTFTeam> teams = new HashMap<>();
  private boolean isEnded = false;
  private boolean allowPVP = false;

  public void setAllowPVP(boolean allowPVP) {
    this.allowPVP = allowPVP;
  }

  public CTFMatch(Lobby lobby) {
    super(lobby);
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase());
  }

  @Override
  public void start() {
    if (phases.isEmpty()) {
      System.out.println("Cannot start a match with no phases.");
      LobbyManager.getInstance().closeLobby(lobby);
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
    Location location =
        template.getPoint(team.getName().toLowerCase() + "Spawn", world).getLocation();
    player.teleport(location);
  }

  public void sortTeams() {
    Map<Player, CTFTeam> preferredTeams = lobby.getPreferredTeam();
    Set<Player> allPlayers = lobby.getPlayers();
    int totalPlayers = allPlayers.size();
    int hardMax = 6; // Hard cap of 6 players per team
    int balancedMax = (totalPlayers + 1) / 2; // For uneven numbers, one team will be larger

    int maxTeamSize = Math.min(hardMax, balancedMax);

    List<Player> redPrefs = new ArrayList<>();
    List<Player> bluePrefs = new ArrayList<>();
    List<Player> noPrefs = new ArrayList<>();

    // 1. Separate players based on preference
    for (Player player : allPlayers) {
      CTFTeam preference = preferredTeams.get(player);
      if (preference == CTFTeam.RED) {
        redPrefs.add(player);
      } else if (preference == CTFTeam.BLUE) {
        bluePrefs.add(player);
      } else {
        noPrefs.add(player);
      }
    }

    // The LinkedHashMap from getPreferredTeam() preserves insertion order.
    // To respect "first come, first served", we sort our preference lists based on their original
    // index.
    List<Player> orderedPrefs = new ArrayList<>(preferredTeams.keySet());
    redPrefs.sort(Comparator.comparingInt(orderedPrefs::indexOf));
    bluePrefs.sort(Comparator.comparingInt(orderedPrefs::indexOf));

    // 2. Assign players with preferences, respecting team size limits
    List<Player> redTeam = new ArrayList<>();
    List<Player> blueTeam = new ArrayList<>();
    List<Player> unassigned = new ArrayList<>(noPrefs);

    for (Player p : redPrefs) {
      if (redTeam.size() < maxTeamSize) redTeam.add(p);
      else unassigned.add(p);
    }
    for (Player p : bluePrefs) {
      if (blueTeam.size() < maxTeamSize) blueTeam.add(p);
      else unassigned.add(p);
    }

    // 3. Assign unassigned players (no-prefs and overflowed prefs) to fill teams
    Collections.shuffle(unassigned); // Shuffle to randomize filler assignment
    for (Player p : unassigned) {
      if (redTeam.size() < blueTeam.size()) {
        redTeam.add(p);
      } else {
        blueTeam.add(p);
      }
    }

    // 4. Finalize team assignments
    redTeam.forEach(p -> teams.put(p.getUniqueId(), CTFTeam.RED));
    blueTeam.forEach(p -> teams.put(p.getUniqueId(), CTFTeam.BLUE));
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
      System.out.println("player = " + player);
      System.out.println("ability = " + ability.getName());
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
    // classes will be used in the future for block adjustments (some classes get them as a part of
    // their passive/active)
    ItemStack itemStack = new ItemStack(team.getBlockMaterial());
    itemStack.setAmount(10);
    return itemStack;
  }

  private Classes getClass(Player player) {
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
  public boolean isEnded() {
    return isEnded;
  }

  @Override
  public void end() {
    if (currentPhase != null) {
      currentPhase.end(this);
      currentPhase = null;
      isEnded = true;
    }
    lobby
        .getPlayers()
        .forEach(
            player -> {
              clearPlayerEffects(player);
              player.closeInventory();
              player.getInventory().clear();
            });
    System.out.println("Match has ended for lobby: " + lobby.getId());
    LobbyManager.getInstance().closeLobby(lobby);
  }

  @Override
  public Set<Material> getPlaceableBlockTypes() {
    return Set.of(CTFTeam.RED.getBlockMaterial(), CTFTeam.BLUE.getBlockMaterial());
  }

  @Override
  public void addPhase(IMatchPhase<CTFMatch> phase) {
    phases.add(phase);
  }

  @Override
  public boolean allowPVP() {
    return allowPVP;
  }

  @Override
  public void removePhase(IMatchPhase<CTFMatch> phase) {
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
  public IMatchPhase<CTFMatch> getCurrentPhase() {
    return currentPhase;
  }

  @Override
  public void setCurrentPhase(IMatchPhase<CTFMatch> phase) {
    this.currentPhase = phase;
  }

  public Lobby getLobby() {
    return lobby;
  }

  public List<IMatchPhase<CTFMatch>> getPhases() {
    return phases;
  }

  public int getCurrentPhaseIndex() {
    return currentPhaseIndex;
  }

  public HashMap<UUID, CTFTeam> getTeams() {
    return teams;
  }
}
