package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.BuildingComponentWrapper;
import me.mortaldev.crusaders.configs.components.wrappers.CapturePointComponentWrapper;
import me.mortaldev.crusaders.configs.components.wrappers.ScoringComponentWrapper;
import me.mortaldev.crusaders.configs.wrappers.CTFWrapper;
import me.mortaldev.crusaders.modules.animations.FlagCaptureAnimation;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.DefaultClassesHolder;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.skins.PlayerSkinData;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.profile.stats.StatType;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.utils.InventoryOrganizer;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Component-based CTF match implementation. Uses modular components for team management, scoring,
 * flags, spawning, building, ultimates, and capture points.
 */
public class CTFMatch extends Match<CTFContext> {

  // ========== COMPONENTS ==========
  private TeamComponent<BaseTeams, CTFContext> teamComponent;
  private FlagComponent<BaseTeams, CTFContext> flagComponent;
  private ScoringComponent<BaseTeams, CTFContext> scoringComponent;
  private SpawnComponent<BaseTeams, CTFContext> spawnComponent;
  private BuildingComponent<BaseTeams, CTFContext> buildingComponent;
  private UltimateComponent<CTFContext> ultimateComponent;
  private CapturePointComponent<BaseTeams, CTFContext> capturePointComponent;
  private DamageComponent<CTFContext> damageComponent;
  private MatchStatsComponent<CTFContext> matchStatsComponent;

  // ========== TRACKING ==========
  private final Map<UUID, Classes> equippedClasses = new HashMap<>();

  // ========== INDICATORS ==========
  private final Map<BaseTeams, List<BlockDisplay>> scoringZoneDisplays =
      new EnumMap<>(BaseTeams.class);
  private final Map<BaseTeams, BukkitTask> scoringZoneParticleTasks =
      new EnumMap<>(BaseTeams.class);

  // Track if game outcome has been announced to prevent duplicate messages
  private boolean outcomeAnnounced = false;

  // ========== SERVICES ==========

  private final ProfileManager profileManager;
  private final ClassesManager classesManager;
  private final LobbyManager lobbyManager;

  public CTFMatch(
      Lobby lobby,
      SpectatorManager spectatorManager,
      ProfileManager profileManager,
      ClassesManager classesManager,
      LobbyManager lobbyManager) {
    super(lobby, new CTFContext(lobby));

    // Initialize and register all components
    initializeComponents();

    // Add phases
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase(spectatorManager));

    this.profileManager = profileManager;
    this.classesManager = classesManager;
    this.lobbyManager = lobbyManager;
  }

  /** Initializes all components with their respective configurations. */
  private void initializeComponents() {
    // 1. Match Stats Component
    matchStatsComponent = new MatchStatsComponent<>(Gamemode.CTF);
    addComponent(matchStatsComponent);

    // 2. Damage Tracker Component
    damageComponent = new DamageComponent<>();
    addComponent(damageComponent);

    // 2. Team Component
    teamComponent =
        new TeamComponent<>(BaseTeams.class, CTFWrapper.Game.maxPlayersPerTeam()) {
          @Override
          protected Map<Player, BaseTeams> getPreferredTeams(Lobby lobby) {
            // Convert ITeamData map to BaseTeams map
            Map<Player, BaseTeams> preferences = new HashMap<>();
            lobby
                .getGamemodeHandler()
                .getTeamPreferences()
                .forEach(
                    (player, team) -> {
                      if (team instanceof BaseTeams) {
                        preferences.put(player, (BaseTeams) team);
                      }
                    });
            return preferences;
          }
        };
    addComponent(teamComponent);

    // 3. Flag Component
    flagComponent = new FlagComponent<>(BaseTeams.class);
    addComponent(flagComponent);

    // Set up flag callbacksonFlagCapture
    flagComponent.setCaptureCallback(this::onFlagCaptured);
    flagComponent.setDropCallback(this::onFlagDropped);
    flagComponent.setPickupCallback(this::onFlagPickedUp);
    flagComponent.setReturnCallback(this::onFlagReturned);

    // 4. Scoring Component
    scoringComponent = new ScoringComponent<>(BaseTeams.class);
    addComponent(scoringComponent);

    // Set up scoring callbacks
    scoringComponent.setWinCallback(this::onTeamWin);
    scoringComponent.setScoreCallback(this::onTeamScore);

    // 5. Spawn Component
    spawnComponent = new SpawnComponent<>(BaseTeams.class);
    addComponent(spawnComponent);

    // Set up spawn callbacks
    spawnComponent.setRespawnCallback(this::onPlayerRespawn);
    spawnComponent.setDeathCallback(this::onPlayerDeath);

    // 6. Building Component
    buildingComponent = new BuildingComponent<>();
    addComponent(buildingComponent);

    // 7. Ultimate Component
    ultimateComponent = new UltimateComponent<>();
    addComponent(ultimateComponent);

    // Set up ultimate callbacks
    ultimateComponent.setPickupCallback(this::onUltimatePickup);
    ultimateComponent.setSpawnCallback(this::onUltimateSpawn);
    lobby.getButtonManager().registerButton(UltimateManager.getInstance().getButton());

    // 8. Capture Point Component
    capturePointComponent = new CapturePointComponent<>(BaseTeams.class);
    addComponent(capturePointComponent);

    // Set up capture point callbacks
    capturePointComponent.setCaptureCallback(this::onCapturePointCaptured);
    capturePointComponent.setClearCallback(this::onCapturePointCleared);

    Main.log("Initialized all CTF components for lobby: " + lobby.getId());
  }

  @Override
  public void start() {
    try {
      Main.log("Starting component-based CTF match for lobby: " + lobby.getId());

      // Store match reference in context for phases to access
      context.setData("match", this);

      // Disable locator bar globally for this world (1.21+)
      World world = lobby.getWorld();
      if (world != null) {
        world.setGameRule(GameRule.LOCATOR_BAR, false);
      }

      // Load flag and spawn locations from template
      loadLocationsFromTemplate();

      // Call parent start (initializes components, starts them, begins first phase)
      super.start();

      // Synchronize player teams across components (must happen after super.start())
      syncPlayerTeamsToComponents();

      // Protect static locations (flags, spawns, ultimates) immediately
      // Capture points will be protected later in PVP phase after they're loaded
      protectStaticAreas();

    } catch (Exception e) {
      Main.severe("Error starting CTF match for lobby " + lobby.getId());
      e.printStackTrace();
    }
  }

  /** Loads flag and spawn locations from the lobby map template. */
  private void loadLocationsFromTemplate() {
    // Load flag locations !! DEPRECATED HANDLED INTERNALLY
    //    Location redFlagLoc =
    //        lobby.getMap().getTemplate().getPointWithWorld("redFlag",
    // lobby.getWorld()).getLocation();
    //    Location blueFlagLoc =
    //        lobby.getMap().getTemplate().getPointWithWorld("blueFlag",
    // lobby.getWorld()).getLocation();
    //
    //    flagComponent.setFlagLocation(CTFTeam.RED, redFlagLoc);
    //    flagComponent.setFlagLocation(CTFTeam.BLUE, blueFlagLoc);

    // Load spawn locations
    Location redSpawnLoc =
        lobby.getMap().getTemplate().getPointWithWorld("redSpawn", lobby.getWorld()).getLocation();
    Location blueSpawnLoc =
        lobby.getMap().getTemplate().getPointWithWorld("blueSpawn", lobby.getWorld()).getLocation();

    spawnComponent.setTeamSpawnLocation(BaseTeams.RED, redSpawnLoc);
    spawnComponent.setTeamSpawnLocation(BaseTeams.BLUE, blueSpawnLoc);

    Main.debugLog("Loaded flag and spawn locations from template for lobby: " + lobby.getId());
  }

  /** Synchronizes player team assignments to all components that need them. */
  private void syncPlayerTeamsToComponents() {
    for (Player player : lobby.getPlayers()) {
      BaseTeams team = teamComponent.getPlayerTeam(player);
      if (team != null) {
        spawnComponent.setPlayerTeam(player, team);
        buildingComponent.setPlayerTeam(player, team);
      }
    }
  }

  /**
   * Equips a player with their selected class loadout, abilities, passives, and team blocks. Items
   * are organized in the hotbar with predetermined ordering: - Weapons (sword, axe, bow, etc.) -
   * Tools (pickaxe, shovel) - Blocks (concrete, etc.) - Ammo (arrows) - placed starting from last
   * inventory slot working backwards
   *
   * @param player The player to equip
   */
  public void equipClass(Player player, BaseTeams team) {
    try {
      clearPassivesAndAbilities(player);
      player.closeInventory();
      player.getInventory().clear();

      Classes classes = getPlayerClass(player);

      if (classes == null) {
        Main.warn("Cannot equip class for player " + player.getName() + " - no class found");
        return;
      }

      if (team == null) {
        Main.warn("Cannot equip class for player " + player.getName() + " - no team assigned");
        return;
      }

      // Collect all items to be placed in inventory
      List<ItemStack> inventoryItems = new ArrayList<>();

      // 1. Collect loadout items (weapons, tools) and equip armor
      collectLoadoutItems(player, classes, team, inventoryItems);

      // 2. Collect ability items and apply effects
      collectAbilityItems(player, classes, inventoryItems);

      // 3. Apply passive effects
      applyPassives(player, classes);

      // 4. Organize inventory with proper hotbar placement
      InventoryOrganizer.organizeInventory(player, inventoryItems);

      ItemStack teamBlocks = createTeamBlocks(classes, team);
      if (teamBlocks.getType() != Material.AIR) {
        int blocksSlot = InventoryOrganizer.getNextAvailableHotbarSlot(inventoryItems);
        player.getInventory().setItem(blocksSlot, teamBlocks);
      }

      // 5. Apply global attributes to player
      applyGlobalAttributes(player, classes);

      // Track that this class is now equipped for this player
      equippedClasses.put(player.getUniqueId(), classes);

      // Track class for stats
      matchStatsComponent.setPlayerClass(player, classes.getId());

      Main.debugLog("Equipped " + classes.getName() + " for " + player.getName());
    } catch (Exception e) {
      Main.severe("Error equipping class for player " + player.getName());
      e.printStackTrace();
    }
  }

  /**
   * Collects loadout items from the player's class into the items list. Armor items are equipped
   * directly, handheld items are added to the list for organization.
   *
   * @param player The player to equip
   * @param classes The player's class
   * @param team The player's team (for armor dyeing)
   * @param items List to collect handheld items into
   */
  private void collectLoadoutItems(
      Player player, Classes classes, BaseTeams team, List<ItemStack> items) {
    // Get player's skin data for custom gear
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    PlayerSkinData skinData = profile != null ? profile.getSkinData() : null;

    // Process gear slots (new attribute-based system)
    for (GearSlot gearSlot : classes.getGear()) {
      // Get player's equipped skin for this gear type, or use default
      String skinId = null;
      if (skinData != null) {
        skinId = skinData.getEquippedSkin(gearSlot.getGearType());
      }

      // Build the item with skin and attributes (with class validation and set support)
      ItemStack itemStack =
          Main.getInstance().getServices().gearBuilder().build(gearSlot, skinId, classes);
      Material type = itemStack.getType();

      if (gearSlot.getGearType().isArmor()) {
        // Armor goes in armor slots, dyed to team color if applicable
        if (Tag.ITEMS_DYEABLE.isTagged(type)) {
          itemStack.editMeta(
              meta -> {
                if (meta instanceof LeatherArmorMeta armorMeta) {
                  armorMeta.setColor(team.getColor());
                }
              });
        }
        player.getInventory().setItem(gearSlot.getGearType().getArmorSlot(), itemStack);
      } else if (type == Material.SHIELD) {
        // Shields go in off-hand
        player.getInventory().setItem(EquipmentSlot.OFF_HAND, itemStack);
      } else {
        // Non-armor gear - place in specified inventory slot or add to items list
        if (gearSlot.getInventorySlot() >= 0) {
          player.getInventory().setItem(gearSlot.getInventorySlot(), itemStack);
        } else {
          items.add(itemStack);
        }
      }
    }

    // Process legacy loadout items (for backwards compatibility and misc items)
    for (LoadoutItem loadoutItem : classes.getLoadout()) {
      ItemStack itemStack = loadoutItem.getAdjustedStack();
      Material type = itemStack.getType();
      EquipmentSlot equipmentSlot = type.getEquipmentSlot();

      if (equipmentSlot == EquipmentSlot.HAND || equipmentSlot == EquipmentSlot.OFF_HAND) {
        // Handheld items will be organized by InventoryOrganizer
        items.add(itemStack);
      } else {
        // Armor goes in armor slots, dyed to team color if applicable
        if (Tag.ITEMS_DYEABLE.isTagged(type)) {
          itemStack.editMeta(
              meta -> {
                if (meta instanceof LeatherArmorMeta armorMeta) {
                  armorMeta.setColor(team.getColor());
                }
              });
        }
        player.getInventory().setItem(equipmentSlot, itemStack);
      }
    }
  }

  /**
   * Collects ability items and applies their effects. Ability items are added to the list for
   * proper organization. Abilities with GearSlots don't add items here (they're handled in
   * collectLoadoutItems).
   *
   * @param player The player to equip
   * @param classes The player's class
   * @param items List to collect ability items into
   */
  private void collectAbilityItems(Player player, Classes classes, List<ItemStack> items) {
    Main.debugLog("Applying abilities for " + player.getName());

    for (ConfiguredTrait configuredTrait : classes.getConfiguredAbilities()) {
      Ability ability = (Ability) configuredTrait.getInstance();
      Main.debugLog("  Applying ability: " + ability.getClass().getSimpleName());
      ability.apply(getLobby(), player);

      // Check if this ability has an associated GearSlot
      // If so, the item is already created in collectLoadoutItems via the gear list
      GearSlot abilityGearSlot = classes.getGearSlotByAbility(configuredTrait.getType());

      if (abilityGearSlot == null) {
        // Only add item for abilities without GearSlots
        LoadoutItem loadoutItem = ability.getLoadoutItem();
        if (loadoutItem != null) {
          items.add(loadoutItem.getAdjustedStack());
        }
      }
      // Note: Items for abilities with GearSlots are handled in collectLoadoutItems
    }
  }

  /** Applies all passive effects from the player's class. */
  private void applyPassives(Player player, Classes classes) {
    Main.debugLog("Applying passives for " + player.getName());
    classes
        .getPassives()
        .forEach(
            passive -> {
              Main.debugLog("  Applying passive: " + passive.getClass().getSimpleName());
              passive.apply(getLobby(), player);
            });
  }

  /**
   * Applies global class attributes directly to the player. These are class-wide bonuses like base
   * movement speed, jump strength, etc.
   *
   * @param player The player to apply attributes to
   * @param classes The player's class
   */
  private void applyGlobalAttributes(Player player, Classes classes) {
    AttributeSet globalAttrs = classes.getGlobalAttributes();
    if (globalAttrs == null || globalAttrs.isEmpty()) {
      return;
    }

    Main.debugLog("Applying global attributes for " + player.getName());

    // MOVEMENT_SPEED
    double movementSpeed = globalAttrs.get(ItemAttribute.MOVEMENT_SPEED);
    if (movementSpeed > 0 && movementSpeed != 1.0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED);
      if (attr != null) {
        double modifier = movementSpeed - 1.0;
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_movement_speed"),
                modifier,
                org.bukkit.attribute.AttributeModifier.Operation.MULTIPLY_SCALAR_1));
      }
    }

    // JUMP_STRENGTH
    double jumpStrength = globalAttrs.get(ItemAttribute.JUMP_STRENGTH);
    if (jumpStrength > 0 && jumpStrength != 1.0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.JUMP_STRENGTH);
      if (attr != null) {
        double modifier = jumpStrength - 1.0;
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_jump_strength"),
                modifier,
                org.bukkit.attribute.AttributeModifier.Operation.MULTIPLY_SCALAR_1));
      }
    }

    // HEALTH_BONUS
    double healthBonus = globalAttrs.get(ItemAttribute.HEALTH_BONUS);
    if (healthBonus > 0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
      if (attr != null) {
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_health_bonus"),
                healthBonus,
                org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER));
        // Heal to new max if increased
        player.setHealth(Math.min(player.getHealth() + healthBonus, attr.getValue()));
      }
    }

    // KNOCKBACK_RESISTANCE
    double kbResist = globalAttrs.get(ItemAttribute.KNOCKBACK_RESISTANCE);
    if (kbResist > 0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE);
      if (attr != null) {
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_knockback_resistance"),
                kbResist,
                org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER));
      }
    }

    // ATTACK_SPEED
    double attackSpeed = globalAttrs.get(ItemAttribute.ATTACK_SPEED);
    if (attackSpeed > 0 && attackSpeed != 1.0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.ATTACK_SPEED);
      if (attr != null) {
        double modifier = attackSpeed - 1.0;
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_attack_speed"),
                modifier,
                org.bukkit.attribute.AttributeModifier.Operation.MULTIPLY_SCALAR_1));
      }
    }

    // BLOCK_REACH
    double blockReach = globalAttrs.get(ItemAttribute.BLOCK_REACH);
    if (blockReach > 0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.BLOCK_INTERACTION_RANGE);
      if (attr != null) {
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_block_reach"),
                blockReach,
                org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER));
      }
    }

    // ENTITY_REACH
    double entityReach = globalAttrs.get(ItemAttribute.ENTITY_REACH);
    if (entityReach > 0) {
      var attr = player.getAttribute(org.bukkit.attribute.Attribute.ENTITY_INTERACTION_RANGE);
      if (attr != null) {
        attr.addModifier(
            new org.bukkit.attribute.AttributeModifier(
                new NamespacedKey(Main.getInstance(), "global_entity_reach"),
                entityReach,
                org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER));
      }
    }
  }

  /**
   * Removes global class attributes from the player. Should be called when class changes or match
   * ends.
   *
   * @param player The player to remove attributes from
   */
  private void removeGlobalAttributes(Player player) {
    String[] modifierNames = {
      "global_movement_speed",
      "global_jump_strength",
      "global_health_bonus",
      "global_knockback_resistance",
      "global_attack_speed",
      "global_block_reach",
      "global_entity_reach"
    };

    org.bukkit.attribute.Attribute[] attributes = {
      org.bukkit.attribute.Attribute.MOVEMENT_SPEED,
      org.bukkit.attribute.Attribute.JUMP_STRENGTH,
      org.bukkit.attribute.Attribute.MAX_HEALTH,
      org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE,
      org.bukkit.attribute.Attribute.ATTACK_SPEED,
      org.bukkit.attribute.Attribute.BLOCK_INTERACTION_RANGE,
      org.bukkit.attribute.Attribute.ENTITY_INTERACTION_RANGE
    };

    for (int i = 0; i < attributes.length; i++) {
      var attr = player.getAttribute(attributes[i]);
      if (attr != null) {
        NamespacedKey key = new NamespacedKey(Main.getInstance(), modifierNames[i]);
        attr.removeModifier(key);
      }
    }
  }

  /**
   * Creates a stack of team-colored blocks for building.
   *
   * @param classes The player's class (may affect block type in future)
   * @param team The player's team
   * @return ItemStack of team blocks
   */
  private ItemStack createTeamBlocks(Classes classes, BaseTeams team) {
    ItemStack itemStack = new ItemStack(team.getBlockMaterial());
    if (DefaultClassesHolder.getInstance().getBuilder().getId().equalsIgnoreCase(classes.getId())) {
      itemStack.setAmount(BuildingComponentWrapper.Building.blocksPerPlayer());
      return itemStack;
    }
    if (!(currentPhase
        instanceof CTFBuildPhase)) { // Only gets blocks in build phase unless builder
      return new ItemStack(Material.AIR);
    }
    itemStack.setAmount(BuildingComponentWrapper.Building.blocksPerPlayer());
    return itemStack;
  }

  /**
   * Gets the class selected by a player. Falls back to first available class if none selected.
   *
   * @param player The player to get the class for
   * @return The player's Classes, or null if no classes exist
   */
  private Classes getPlayerClass(Player player) {
    try {
      Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());

      Optional<Classes> optionalClasses = classesManager.getByID(profile.getClassesID());

      if (optionalClasses.isEmpty()) {
        // No class selected - assign first available class
        Optional<Classes> first = classesManager.getSet().stream().findFirst();

        if (first.isEmpty()) {
          Main.warn(
              "No classes found in ClassesManager. Cannot equip class for player "
                  + player.getName());
          return null;
        }

        // Update profile with default class
        profile.setClassesID(first.get().getId());
        profileManager.update(profile);
        return first.get();
      }

      return optionalClasses.get();
    } catch (Exception e) {
      Main.severe("Error getting class for player " + player.getName());
      e.printStackTrace();
      return null;
    }
  }

  // ========== Callback Handlers ==========

  private void onCapturePointCaptured(BaseTeams team, CapturePoint<BaseTeams, CTFContext> point) {
    Main.debugLog("Capture point '" + point.getId() + "' captured by " + team.name());
    if (currentPhase instanceof CTFPVPPhase ctfpvpPhase) {
      ctfpvpPhase.updateCapturePointStatus(capturePointComponent);
    }
  }

  private void onCapturePointCleared(BaseTeams team) {
    Main.debugLog("Capture point cleared from " + team.name());
    if (currentPhase instanceof CTFPVPPhase ctfpvpPhase) {
      ctfpvpPhase.updateCapturePointStatus(capturePointComponent);
    }
  }

  /**
   * Public method called by CTFPVPPhase when a flag capture occurs. This delegates to the private
   * callback and ensures proper scoring flow.
   */
  public void handleFlagCapture(BaseTeams scoringTeam, BaseTeams capturedFlagTeam, Player carrier) {
    onFlagCaptured(scoringTeam, capturedFlagTeam, carrier);
  }

  private void onFlagCaptured(BaseTeams attackingTeam, BaseTeams defendingTeam, Player carrier) {
    hideScoringZone(attackingTeam);
    flagComponent.returnFlag(defendingTeam, false, context);

    // Record flag capture stat
    matchStatsComponent.recordFlagCapture(carrier);

    // Play epic capture animation at the capture location
    Location captureLocation = carrier.getLocation();
    FlagCaptureAnimation captureAnimation =
        new FlagCaptureAnimation(attackingTeam.getColor(), carrier);
    captureAnimation.startAnimation(captureLocation);

    // Broadcast capture message
    String message =
        CTFWrapper.Messages.flagCaptured()
            .replace("{team_color}", attackingTeam.getColorCode())
            .replace("{player_name}", carrier.getName())
            .replace("{opposing_team_color}", defendingTeam.getColorCode())
            .replace("{opposing_team}", defendingTeam.getDisplayName());
    lobby.broadcast(message);

    // Award points
    boolean won = scoringComponent.addScore(attackingTeam);

    // Play sound for everyone
    lobby.broadcast(Sound.ITEM_GOAT_HORN_SOUND_1, 1, 2);

    // flagComponent.setFlagStatus(defendingTeam, FlagComponent.FlagStatus.SAFE);

    if (!won) {
      // Return flag to base
      flagComponent.returnFlag(defendingTeam, false, context);
    }
  }

  private void onFlagDropped(BaseTeams team, Player player, Location location) {
    // Hide scoring zone when flag is dropped

    lobby.broadcast(location, Sound.ENTITY_PHANTOM_FLAP, 1f, 2f);
    BaseTeams playerTeam = teamComponent.getPlayerTeam(player);
    if (playerTeam != null) {
      hideScoringZone(playerTeam);
    }

    // flagComponent.setFlagStatus(team, FlagComponent.FlagStatus.DROPPED);

    if (currentPhase instanceof CTFPVPPhase ctfpvpPhase) {
      ctfpvpPhase.updateFlagDisplay(flagComponent);
    }
  }

  private void onFlagPickedUp(BaseTeams team, Player player) {
    lobby.broadcast(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 0.75f, 0.8f);

    // Record flag taken stat
    matchStatsComponent.recordFlagTaken(player);

    // Show scoring zone for the player's team when they pick up enemy flag
    BaseTeams playerTeam = teamComponent.getPlayerTeam(player);
    if (playerTeam != null && playerTeam != team) {
      // Player picked up enemy flag, show their team's scoring zone
      showScoringZone(playerTeam, player);
    }

    // flagComponent.setFlagStatus(team, FlagComponent.FlagStatus.TAKEN);

    if (currentPhase instanceof CTFPVPPhase ctfpvpPhase) {
      ctfpvpPhase.updateFlagDisplay(flagComponent);
    }
  }

  private void onFlagReturned(BaseTeams team, boolean sendMessage) {
    if (sendMessage) {
      String message =
          CTFWrapper.Messages.flagReturned()
              .replace("{team_color}", team.getColorCode())
              .replace("{team}", team.getDisplayName());
      lobby.broadcast(message);
    }
    // flagComponent.setFlagStatus(team, FlagComponent.FlagStatus.SAFE);

    if (currentPhase instanceof CTFPVPPhase ctfpvpPhase) {
      ctfpvpPhase.updateFlagDisplay(flagComponent);
    }
  }

  private void onGameDraw() {
    if (outcomeAnnounced) {
      return; // Prevent duplicate draw announcements
    }
    outcomeAnnounced = true;

    // Record games played for all players (no win/loss on draw)
    for (Player player : lobby.getPlayers()) {
      matchStatsComponent.increment(player, StatType.GAMES_PLAYED);
    }

    runEndGameRoutine(() -> lobby.broadcast(CTFWrapper.Messages.gameDraw()));
  }

  private void onTeamWin(BaseTeams winningTeam) {
    if (outcomeAnnounced) {
      return; // Prevent duplicate win announcements
    }
    outcomeAnnounced = true;
    Main.debugLog("Team " + winningTeam.name() + " won the match!");

    // Record wins and losses for all players
    for (BaseTeams team : BaseTeams.values()) {
      for (Player player : teamComponent.getTeamPlayers(team)) {
        if (team == winningTeam) {
          matchStatsComponent.recordWin(player);
        } else {
          matchStatsComponent.recordLoss(player);
        }
      }
    }

    String message =
        CTFWrapper.Messages.teamWin()
            .replace("{team_color}", winningTeam.getColorCode())
            .replace("{team}", winningTeam.getDisplayName());
    runEndGameRoutine(
        () -> {
          lobby.broadcast(message);
          getTeamComponent()
              .getTeamPlayers(winningTeam)
              .forEach(
                  player -> {
                    player.sendMessage(
                        TextUtil.format(
                            "&6+"
                                + ScoringComponentWrapper.Scoring.Rewards.WinGame.coins()
                                + " Coins for Winning"));
                    player.sendMessage(
                        TextUtil.format(
                            "&3+"
                                + ScoringComponentWrapper.Scoring.Rewards.WinGame.xp()
                                + "XP for Winning"));
                  });
        });
  }

  private void runEndGameRoutine(Runnable teamRunnable) {
    lobby.setStatus(LobbyStatus.CLOSED);
    teamRunnable.run();
    // map review

    lobby.getWorld().sendMessage(TextUtil.format("&7&oThis game will close in 15 seconds."));
    lobby
        .getWorld()
        .sendMessage(
            TextUtil.format(
                "&3&lNew Game? ##&2&l[YES]##cmd:/play ctf##ttp:&7Click to play another match!## - ##&c&l[NO]##cmd:/spawn##ttp:&7Click to return to spawn##"));
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              lobbyManager.closeLobby(lobby);
            },
            15 * 20L);
  }

  /**
   * Protects static game areas from block placement (flags, spawns, ultimates). Called during match
   * start. Capture points are protected later in PVP phase after they're loaded.
   */
  private void protectStaticAreas() {
    Template template = lobby.getMap().getTemplate();
    World world = lobby.getWorld();

    // Protect flag spawns (2 blocks tall)
    for (BaseTeams team : BaseTeams.values()) {
      Location flagLoc = flagComponent.getFlag(team).getSpawnLocation();
      if (flagLoc != null) {
        buildingComponent.protectArea(flagLoc, 0.5, 2);
        Main.debugLog("Protected " + team.name() + " flag location");
      }
    }

    // Protect spawn points (2 blocks tall)
    for (BaseTeams team : BaseTeams.values()) {
      Location spawnLoc = spawnComponent.getTeamSpawnLocation(team);
      if (spawnLoc != null) {
        buildingComponent.protectArea(spawnLoc, 1, 2);
        Main.debugLog("Protected " + team.name() + " spawn location");
      }
    }

    // Protect ultimate spawn locations (3x3 area)
    Location location = ultimateComponent.getUltSpawn(template, world).getLocation();
    if (location != null) {
      buildingComponent.protectArea(location, 2, 3);
      Main.debugLog("Protected ultimate spawn location");
    }

    // Protect capture points from template (before they're loaded into component)
    if (CapturePointComponentWrapper.CapturePoints.enabled()) {
      List<Map<String, Object>> points = CapturePointComponentWrapper.CapturePoints.points();
      for (Map<String, Object> pointMap : points) {
        String name = (String) pointMap.get("name");

        try {
          // Get location from template
          Location captureLoc = template.getPointWithWorld(name, world).getLocation();

          if (captureLoc != null) {
            // Use the capture point's radius + small buffer, 3 blocks tall
            buildingComponent.protectArea(captureLoc, 2, 3);
            Main.debugLog("Protected capture point '" + name + "' with radius 2");
          }
        } catch (Exception e) {
          Main.warn("Failed to protect capture point '" + name + "': " + e.getMessage());
        }
      }
    }

    Main.log("Protected static areas (flags, spawns, ultimates, capture points) from building");
  }

  private String formatLocation(Location loc) {
    return String.format(
        "(%d, %d, %d) in %s",
        loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), loc.getWorld().getName());
  }

  @Override
  public void end() {
    // Cleanup scoring zone indicators
    for (BaseTeams team : BaseTeams.values()) {
      hideScoringZone(team);
    }

    // Cleanup abilities and passives
    cleanupClassTraits();

    // Clear the equipped classes tracking map
    equippedClasses.clear();

    // Check if this is a natural end or forced shutdown
    boolean isShutdown = !Main.getInstance().isEnabled();

    if (isShutdown) {
      // Plugin is shutting down - give rewards immediately without announcements
      giveRewards();
    } else {
      // Natural game end - run full end game routine with countdown
      decideOutcome();
    }

    super.end();
  }

  /**
   * Cleans up all abilities and passives for this lobby. Called when the match ends to prevent
   * memory leaks and state issues on reload.
   */
  private void cleanupClassTraits() {
    // Get all unique classes used in this match
    Set<Classes> usedClasses = new HashSet<>();
    for (Player player : lobby.getPlayers()) {
      Classes playerClass = getPlayerClass(player);
      if (playerClass != null) {
        usedClasses.add(playerClass);
      }
    }

    // Cleanup all abilities and passives
    for (Classes classes : usedClasses) {
      for (Ability ability : classes.getAbilities()) {
        ability.cleanup(lobby);
      }
      for (Passive passive : classes.getPassives()) {
        passive.cleanup(lobby);
      }
    }

    Main.debugLog("Cleaned up class traits for lobby: " + lobby.getId());
  }

  public void decideOutcome() {
    BaseTeams winningTeam = scoringComponent.getTeamWithHighestScore();
    if (winningTeam == null) {
      onGameDraw();
    } else {
      onTeamWin(winningTeam);
    }
  }

  private void giveRewards() {
    // TODO: Give rewards based on final scores without announcements
    // This is called during shutdown for immediate reward distribution
    BaseTeams winningTeam = scoringComponent.getTeamWithHighestScore();
    if (winningTeam != null) {
      getTeamComponent()
          .getTeamPlayers(winningTeam)
          .forEach(
              player -> {
                // TODO: Actually give coins and XP when reward system is implemented
                // For now just log it
                Main.debugLog(
                    "Would give "
                        + player.getName()
                        + " "
                        + ScoringComponentWrapper.Scoring.Rewards.WinGame.coins()
                        + " coins and "
                        + ScoringComponentWrapper.Scoring.Rewards.WinGame.xp()
                        + " XP");
              });
    }
  }

  private void onTeamScore(BaseTeams team, int newScore) {
    if (!(currentPhase instanceof CTFPVPPhase ctfpvpPhase)) {
      return;
    }
    ctfpvpPhase.updateScoreDisplay(scoringComponent);
  }

  private void onPlayerRespawn(Player player, BaseTeams team) {
    Main.debugLog("Player " + player.getName() + " respawned on team " + team.name());

    // equipClass already clears passives/abilities before re-applying them
    equipClass(player, team);
  }

  public void clearPassivesAndAbilities(Player player) {
    // Clean up the PREVIOUSLY EQUIPPED class, not the current selection
    Classes equippedClass = equippedClasses.get(player.getUniqueId());

    if (equippedClass != null) {
      Main.debugLog(
          "Clearing previously equipped class for "
              + player.getName()
              + " (Was: "
              + equippedClass.getName()
              + ")");

      for (Ability ability : equippedClass.getAbilities()) {
        Main.debugLog("  Removing ability: " + ability.getClass().getSimpleName());
        ability.remove(lobby, player);
      }
      for (Passive passive : equippedClass.getPassives()) {
        Main.debugLog("  Removing passive: " + passive.getClass().getSimpleName());
        passive.remove(lobby, player);
      }

      // Remove global attributes
      removeGlobalAttributes(player);

      Main.debugLog("Finished clearing for " + player.getName());
    } else {
      Main.debugLog(
          "No previously equipped class found for " + player.getName() + " - skipping clear");
    }
  }

  private void onPlayerDeath(Player player, BaseTeams team) {
    Optional<Player> flagHolder = flagComponent.getFlagHolder(team);
    if (flagHolder.isPresent() && flagHolder.get() == player) {

      flagComponent.dropFlag(player);
    }
  }

  private void onUltimatePickup(Player player, Location location) {

    String message =
        "temp"; // config.getMessageUltimatePickedUp().replace("{player}", player.getName());
    lobby.broadcast(message);
  }

  private void onUltimateSpawn(Location location) {
    Main.debugLog("Ultimate spawned at " + location);
  }

  // ========== Component Accessors ==========

  public TeamComponent<BaseTeams, CTFContext> getTeamComponent() {
    return teamComponent;
  }

  public FlagComponent<BaseTeams, CTFContext> getFlagComponent() {
    return flagComponent;
  }

  public ScoringComponent<BaseTeams, CTFContext> getScoringComponent() {
    return scoringComponent;
  }

  public SpawnComponent<BaseTeams, CTFContext> getSpawnComponent() {
    return spawnComponent;
  }

  public DamageComponent<CTFContext> getDamageComponent() {
    return damageComponent;
  }

  public BuildingComponent<BaseTeams, CTFContext> getBuildingComponent() {
    return buildingComponent;
  }

  public UltimateComponent<CTFContext> getUltimateComponent() {
    return ultimateComponent;
  }

  public CapturePointComponent<BaseTeams, CTFContext> getCapturePointComponent() {
    return capturePointComponent;
  }

  public MatchStatsComponent<CTFContext> getMatchStatsComponent() {
    return matchStatsComponent;
  }

  // ========== IMatch Overrides ==========

  @Override
  public Location getPlayerSpawn(Player player) {
    return spawnComponent.getPlayerSpawnLocation(player);
  }

  @Override
  public Set<Material> getPlaceableBlockTypes() {
    return buildingComponent.getAllowedBlocks();
  }

  @Override
  public boolean isPlayerDead(Player player) {
    return spawnComponent.isPlayerDead(player);
  }

  @Override
  public boolean isAllowPVP() {
    // Delegate to current phase
    if (getCurrentPhase() instanceof CTFPVPPhase) {
      return true;
    }
    return false;
  }

  // ========== Scoring Zone Indicators ==========

  private void showScoringZone(BaseTeams team, Player flagHolder) {
    // Hide any existing zone first
    hideScoringZone(team);

    Location spawnLocation = spawnComponent.getTeamSpawnLocation(team);
    if (spawnLocation == null || spawnLocation.getWorld() == null) {
      return;
    }

    List<BlockDisplay> displays = new ArrayList<>();
    World world = spawnLocation.getWorld();

    // Create 3x3 grid of glowing blocks at the same Y level
    int centerX = spawnLocation.getBlockX();
    int centerY = spawnLocation.getBlockY();
    int centerZ = spawnLocation.getBlockZ();

    for (int x = -1; x <= 1; x++) {
      for (int z = -1; z <= 1; z++) {
        Location blockLoc = new Location(world, centerX + x, centerY, centerZ + z);

        // Create glowing BlockDisplay (only visible to flag holder)
        BlockDisplay display =
            world.spawn(
                blockLoc.clone().add(0.5, 0, 0.5),
                BlockDisplay.class,
                bd -> {
                  // Use glowing white stained glass
                  BlockData glassData = Bukkit.createBlockData(Material.WHITE_STAINED_GLASS);
                  bd.setBlock(glassData);

                  // Set transformation for proper positioning
                  Vector3f scale = new Vector3f(1.0f, 0.1f, 1.0f);
                  Vector3f translation = new Vector3f(-0.5f, 0f, -0.5f);
                  AxisAngle4f leftRotation = new AxisAngle4f(0, 0, 0, 1);
                  AxisAngle4f rightRotation = new AxisAngle4f(0, 0, 0, 1);

                  Transformation transformation =
                      new Transformation(translation, leftRotation, scale, rightRotation);
                  bd.setTransformation(transformation);

                  // Make it glow
                  bd.setGlowing(true);
                  bd.setBrightness(new Display.Brightness(15, 15));
                  bd.setViewRange(32.0f);

                  // Set glow color to team color
                  bd.setGlowColorOverride(team.getColor());
                });

        // Make display visible only to the flag holder
        for (Player player : lobby.getPlayers()) {
          if (player != flagHolder) {
            player.hideEntity(Main.getInstance(), display);
          }
        }

        displays.add(display);
      }
    }

    scoringZoneDisplays.put(team, displays);

    // Start particle effect (visible to everyone)
    startScoringZoneParticles(team, spawnLocation);
  }

  private void hideScoringZone(BaseTeams team) {
    // Remove BlockDisplays
    List<BlockDisplay> displays = scoringZoneDisplays.remove(team);
    if (displays != null) {
      for (BlockDisplay display : displays) {
        if (display != null && !display.isDead()) {
          display.remove();
        }
      }
    }

    // Cancel particle task
    BukkitTask particleTask = scoringZoneParticleTasks.remove(team);
    if (particleTask != null && !particleTask.isCancelled()) {
      particleTask.cancel();
    }
  }

  private void startScoringZoneParticles(BaseTeams team, Location spawnLocation) {
    if (spawnLocation == null || spawnLocation.getWorld() == null) {
      return;
    }

    World world = spawnLocation.getWorld();
    Color teamColor = team.getColor();

    BukkitTask particleTask =
        new BukkitRunnable() {
          int tick = 0;

          @Override
          public void run() {
            // Stop if scoring zone was removed
            if (!scoringZoneDisplays.containsKey(team)) {
              cancel();
              return;
            }

            tick++;

            // Create particles around the perimeter of the 3x3 area
            int centerX = spawnLocation.getBlockX();
            int centerY = spawnLocation.getBlockY();
            int centerZ = spawnLocation.getBlockZ();

            // Animated particles rising from the zone
            for (int i = 0; i < 4; i++) {
              double angle = (tick * 0.1) + (i * Math.PI / 2);
              double radius = 1.5;
              double x = centerX + 0.5 + Math.cos(angle) * radius;
              double z = centerZ + 0.5 + Math.sin(angle) * radius;
              double y = centerY + 0.1 + (Math.sin(tick * 0.05 + i) * 0.3);

              Location particleLoc = new Location(world, x, y, z);
              world.spawnParticle(
                  Particle.DUST,
                  particleLoc,
                  1,
                  0.05,
                  0.05,
                  0.05,
                  0,
                  new Particle.DustOptions(teamColor, 1.2f));
            }

            // Ring particles at ground level every 10 ticks
            if (tick % 10 == 0) {
              for (int i = 0; i < 16; i++) {
                double angle = (i / 16.0) * 2 * Math.PI;
                double radius = 2.0;
                double x = centerX + 0.5 + Math.cos(angle) * radius;
                double z = centerZ + 0.5 + Math.sin(angle) * radius;

                Location ringLoc = new Location(world, x, centerY + 0.1, z);
                world.spawnParticle(
                    Particle.DUST,
                    ringLoc,
                    1,
                    0,
                    0,
                    0,
                    0,
                    new Particle.DustOptions(teamColor, 0.8f));
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 2L); // Run every 2 ticks for smooth animation

    scoringZoneParticleTasks.put(team, particleTask);
  }
}
