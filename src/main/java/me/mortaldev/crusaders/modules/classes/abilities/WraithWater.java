package me.mortaldev.crusaders.modules.classes.abilities;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers;
import com.comphenix.protocol.wrappers.Pair;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import me.mortaldev.config2.ConfigManager;
import me.mortaldev.config2.ConfigSection;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public class WraithWater extends Ability implements Listen {

  private static final WraithWater instance = new WraithWater();
  private final Set<UUID> invisiblePlayers = new HashSet<>();
  private final Map<UUID, BukkitTask> invisibilityTasks = new ConcurrentHashMap<>();
  private PacketAdapter equipmentListener;

  private WraithWater() {
    setupPacketListener();
  }

  private ConfigSection getConfig() {
    return ConfigManager.getInstance().getSection("abilities", "wraith-water");
  }

  private int getDuration() {
    return getConfig().getInt("duration");
  }

  @Override
  public void cleanup(Lobby lobby) {
    invisibilityTasks.values().forEach(BukkitTask::cancel);
    for (UUID uuid : invisiblePlayers) {
      Player player = Bukkit.getPlayer(uuid);
      if (player == null) {
        continue;
      }
      makeVisible(player);
    }
  }

  private void setupPacketListener() {
    ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();

    // Equipment packet listener
    equipmentListener =
        new PacketAdapter(
            Main.getInstance(), ListenerPriority.NORMAL, PacketType.Play.Server.ENTITY_EQUIPMENT) {
          @Override
          public void onPacketSending(PacketEvent event) {
            PacketContainer packet = event.getPacket();
            int entityId = packet.getIntegers().read(0);

            // Check if this equipment packet is for an invisible player
            Player targetPlayer = null;
            for (Player player : Bukkit.getOnlinePlayers()) {
              if (player.getEntityId() == entityId
                  && invisiblePlayers.contains(player.getUniqueId())) {
                targetPlayer = player;
                break;
              }
            }

            if (targetPlayer != null) {
              // Replace equipment with empty slots
              List<Pair<EnumWrappers.ItemSlot, ItemStack>> emptyEquipment = new ArrayList<>();
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.MAINHAND, new ItemStack(Material.AIR)));
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.OFFHAND, new ItemStack(Material.AIR)));
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.HEAD, new ItemStack(Material.AIR)));
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.CHEST, new ItemStack(Material.AIR)));
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.LEGS, new ItemStack(Material.AIR)));
              emptyEquipment.add(
                  new Pair<>(EnumWrappers.ItemSlot.FEET, new ItemStack(Material.AIR)));

              packet.getSlotStackPairLists().write(0, emptyEquipment);
            }
          }
        };

    protocolManager.addPacketListener(equipmentListener);

    // Entity metadata listener - trick clients into thinking invisible player is walking (not
    // sprinting)
    // This prevents sprint particles from showing
    protocolManager.addPacketListener(
        new PacketAdapter(
            Main.getInstance(), ListenerPriority.NORMAL, PacketType.Play.Server.ENTITY_METADATA) {
          @Override
          public void onPacketSending(PacketEvent event) {
            if (invisiblePlayers.isEmpty()) return;

            PacketContainer packet = event.getPacket();
            int entityId = packet.getIntegers().read(0);

            // Check if this metadata is for an invisible player
            Player targetPlayer = null;
            for (Player player : Bukkit.getOnlinePlayers()) {
              if (player.getEntityId() == entityId
                  && invisiblePlayers.contains(player.getUniqueId())) {
                targetPlayer = player;
                break;
              }
            }

            if (targetPlayer == null) return;

            // Don't modify for the invisible player themselves
            if (event.getPlayer() != null
                && event.getPlayer().getUniqueId().equals(targetPlayer.getUniqueId())) {
              return;
            }

            // Modify the metadata to remove sprinting flag
            // In Paper/1.21+, DataValue has: id (int), serializer, value (Object)
            try {
              // Get the raw list from the packet without conversion
              var listModifier = packet.getModifier().withType(List.class);
              List<?> packedItems = (List<?>) listModifier.read(0);

              if (packedItems != null && !packedItems.isEmpty()) {
                List<Object> modifiedItems = new ArrayList<>();
                boolean modified = false;

                // Iterate through the raw DataValue objects
                for (Object item : packedItems) {
                  try {
                    var itemClass = item.getClass();

                    // Find the id, serializer, and value fields
                    java.lang.reflect.Field idField = null;
                    java.lang.reflect.Field serializerField = null;
                    java.lang.reflect.Field valueField = null;

                    for (var field : itemClass.getDeclaredFields()) {
                      field.setAccessible(true);
                      if (field.getName().equals("id") && field.getType().equals(int.class)) {
                        idField = field;
                      } else if (field.getName().equals("serializer")) {
                        serializerField = field;
                      } else if (field.getName().equals("value")
                          && field.getType().equals(Object.class)) {
                        valueField = field;
                      }
                    }

                    if (idField != null && serializerField != null && valueField != null) {
                      int id = (Integer) idField.get(item);
                      Object serializer = serializerField.get(item);
                      Object value = valueField.get(item);

                      // Index 0 contains entity flags as byte
                      // Bit 3 (0x08) is the sprinting flag
                      if (id == 0 && value instanceof Byte) {
                        byte flags = (Byte) value;
                        // Remove sprinting flag (bit 3)
                        byte newFlags = (byte) (flags & ~0x08);

                        if (flags != newFlags) {
                          // Create new DataValue with modified flags
                          // Constructor: DataValue(int id, EntityDataSerializer serializer, Object
                          // value)
                          var constructor =
                              itemClass.getDeclaredConstructor(
                                  int.class, serializerField.getType(), Object.class);
                          constructor.setAccessible(true);
                          Object newItem = constructor.newInstance(id, serializer, newFlags);
                          modifiedItems.add(newItem);
                          modified = true;
                          Main.debugLog(
                              "[WraithWater] Removed sprint flag for "
                                  + targetPlayer.getName()
                                  + ": "
                                  + flags
                                  + " -> "
                                  + newFlags);
                        } else {
                          modifiedItems.add(item);
                        }
                      } else {
                        modifiedItems.add(item);
                      }
                    } else {
                      modifiedItems.add(item);
                    }
                  } catch (Exception e) {
                    Main.debugLog(
                        "[WraithWater] Error processing metadata item: " + e.getMessage());
                    modifiedItems.add(item);
                  }
                }

                // Replace the list in the packet if we modified anything
                if (modified) {
                  listModifier.write(0, modifiedItems);
                }
              }
            } catch (Exception e) {
              Main.debugLog("[WraithWater] Error modifying metadata: " + e.getMessage());
              e.printStackTrace();
            }
          }
        });
  }

  public static WraithWater getInstance() {
    return instance;
  }

  @Override
  public void execute(PlayerInteractEvent event) {}

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {
    UUID playerUUID = player.getUniqueId();
    if (invisiblePlayers.contains(playerUUID)) {
      makeVisible(player);
    }
  }

  private void makeInvisible(Player player) {
    UUID playerUUID = player.getUniqueId();
    player.setArrowsInBody(0);
    invisiblePlayers.add(playerUUID);

    // Apply invisibility potion effect (hides player model and should hide particles)
    // ambient = false, particles = false, icon = false
    player.addPotionEffect(
        new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

    // Make player silent to others (no footstep sounds)
    player.setSilent(true);

    // Force equipment update to trigger packet listener
    refreshEquipmentForAllPlayers(player);

    // Play subtle activation sound only to the player
    player.playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.3F, 2.0F);
  }

  private void refreshEquipmentForAllPlayers(Player player) {
    // Send equipment packets to all other players to trigger our packet listener
    ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();
    PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.ENTITY_EQUIPMENT);

    packet.getIntegers().write(0, player.getEntityId());

    // Create equipment list with actual items (will be intercepted and replaced by packet listener)
    List<Pair<EnumWrappers.ItemSlot, ItemStack>> equipmentList = new ArrayList<>();
    equipmentList.add(
        new Pair<>(EnumWrappers.ItemSlot.MAINHAND, player.getInventory().getItemInMainHand()));
    equipmentList.add(
        new Pair<>(EnumWrappers.ItemSlot.OFFHAND, player.getInventory().getItemInOffHand()));
    equipmentList.add(new Pair<>(EnumWrappers.ItemSlot.HEAD, player.getInventory().getHelmet()));
    equipmentList.add(
        new Pair<>(EnumWrappers.ItemSlot.CHEST, player.getInventory().getChestplate()));
    equipmentList.add(new Pair<>(EnumWrappers.ItemSlot.LEGS, player.getInventory().getLeggings()));
    equipmentList.add(new Pair<>(EnumWrappers.ItemSlot.FEET, player.getInventory().getBoots()));

    packet.getSlotStackPairLists().write(0, equipmentList);

    // Send to all other players (packet listener will intercept and replace with empty)
    for (Player otherPlayer : Bukkit.getOnlinePlayers()) {
      if (!otherPlayer.equals(player)) {
        try {
          protocolManager.sendServerPacket(otherPlayer, packet);
        } catch (Exception e) {
          e.printStackTrace();
        }
      }
    }
  }

  private void makeVisible(Player player) {
    UUID playerUUID = player.getUniqueId();

    if (!invisiblePlayers.contains(playerUUID)) {
      return;
    }

    invisiblePlayers.remove(playerUUID);

    // Cancel scheduled task if exists
    BukkitTask task = invisibilityTasks.remove(playerUUID);
    if (task != null) {
      task.cancel();
    }

    // Remove invisibility effect
    player.removePotionEffect(PotionEffectType.INVISIBILITY);

    // Remove silent flag (restore footstep sounds)
    player.setSilent(false);

    // Refresh equipment to show actual items (packet listener won't intercept anymore)
    refreshEquipmentForAllPlayers(player);

    player.sendMessage(TextUtil.format("&7Your invisibility has worn off."));
    player.sendActionBar(TextUtil.format("&7Your invisibility has worn off."));
  }

  @EventHandler
  public void onPlayerConsume(PlayerItemConsumeEvent event) {
    ItemStack consumedItem = event.getItem();
    if (!consumedItem.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    UUID playerUUID = player.getUniqueId();

    event.setItem(new ItemStack(Material.AIR));
    String displayName = getLoadoutItem().getDisplayName().replace("&7 (consume)", "");
    player.sendMessage(TextUtil.format(displayName + "&f has activated!"));
    player.sendActionBar(TextUtil.format(displayName + "&f has activated!"));

    // Make player invisible
    makeInvisible(player);

    // Schedule task to make player visible after duration
    int duration = getDuration(); // Default: 7 seconds
    BukkitTask task =
        Bukkit.getScheduler()
            .runTaskLater(Main.getInstance(), () -> makeVisible(player), duration * 20L);

    invisibilityTasks.put(playerUUID, task);
  }

  @EventHandler
  public void onEntityDamage(EntityDamageEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    UUID playerUUID = player.getUniqueId();
    if (event.getDamageSource().getCausingEntity() instanceof Player attacker) { // Prevent spectators from revealing
      if (SpectatorManager.getInstance().isSpectating(attacker)) {
        return;
      }
    }

    // If player is invisible and takes damage, make them visible
    if (invisiblePlayers.contains(playerUUID)) {
      makeVisible(player);
    }
  }

  @EventHandler
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    // Check if the damager is an invisible player
    if (!(event.getDamager() instanceof Player)) {
      return;
    }

    Player damager = (Player) event.getDamager();
    UUID damagerUUID = damager.getUniqueId();

    // If damager is invisible and attacks, make them visible
    if (invisiblePlayers.contains(damagerUUID)) {
      makeVisible(damager);
    }
  }

  @Override
  public String getDefaultName() {
    return "Wraith Water";
  }

  @Override
  public String getDefaultDescription() {
    return "&fMakes you completely &dinvisible&f for &e7s&f. Ends if you take damage.";
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack potion = ItemStackHelper.builder(Material.POTION).build();
    potion.editMeta(
        PotionMeta.class,
        meta -> {
          meta.setColor(org.bukkit.Color.PURPLE);
          meta.setMaxStackSize(1);
        });

    // Set consume duration to 0.5 seconds using Paper's Consumable component
    Consumable fastConsume = Consumable.consumable().consumeSeconds(0.5f).build();
    potion.setData(DataComponentTypes.CONSUMABLE, fastConsume);

    return new LoadoutItem(potion)
        .setDisplayName(
            "&#722D6D&lW&#772E74&lr&#7D2F7B&la&#823081&li&#873188&lt&#8C328F&lh &#97339D&lW&#9C34A4&la&#A135AA&lt&#A736B1&le&#AC37B8&lr&7 (consume)")
        .setDescription(
            "&fMakes you completely &dinvisible&f for &e7s&f. Ends if you take damage or attacking.");
  }
}
