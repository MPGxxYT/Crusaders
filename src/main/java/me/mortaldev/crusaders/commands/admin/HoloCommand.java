package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import me.mortaldev.crusaders.modules.holos.HoloAPI;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.holos.HologramRow;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;

import java.util.concurrent.atomic.AtomicInteger;

@CommandAlias("holo|hologram")
@CommandPermission("crusaders.admin")
public class HoloCommand extends BaseCommand {
  
  private final HologramManager hologramManager;

  public HoloCommand(HologramManager hologramManager) {
    this.hologramManager = hologramManager;
  }

  // ========== Create Commands ==========

  @Subcommand("create")
  @Syntax("<id> <type> <content...>")
  @CommandCompletion("@nothing @hologramTypes @nothing")
  @Description("Create a hologram. Types: text, image, button, buttonimage, row")
  public void create(Player player, String id, String type, @Optional String[] contentArgs) {
    if (id == null || id.isEmpty() || type == null) {
      player.sendMessage("§cUsage: /holo create <id> <type> <content...>");
      player.sendMessage("§7Types: text, image, button, buttonimage, row");
      return;
    }

    HoloAPI.Builder builder = HoloAPI.create(id)
        .at(getBlockCenteredLocation(player))
        .persistent(true);

    String displayContent;

    switch (type.toLowerCase()) {
      case "text":
        String text = contentArgs != null && contentArgs.length > 0
            ? String.join(" ", contentArgs)
            : "&6&lHologram";
        builder.addText(text);
        displayContent = text.replace("&", "§");
        break;

      case "image":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo create <id> image <imageKey> [scale]");
          return;
        }
        String imageKey = contentArgs[0];
        if (contentArgs.length >= 2) {
          try {
            float scale = Float.parseFloat(contentArgs[1]);
            builder.scale(scale);
          } catch (NumberFormatException ignored) {}
        }
        builder.addImage(imageKey);
        displayContent = imageKey;
        break;

      case "button":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo create <id> button <buttonId> <text...>");
          return;
        }
        String btnId = contentArgs[0];
        String btnText = String.join(" ", java.util.Arrays.copyOfRange(contentArgs, 1, contentArgs.length));
        builder.addButton(btnId, btnText, p -> {
          p.sendMessage("§aYou clicked: §f" + btnText);
        });
        displayContent = btnText.replace("&", "§");
        break;

      case "buttonimage":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo create <id> buttonimage <buttonId> <imageKey>");
          return;
        }
        String btnImgId = contentArgs[0];
        String btnImgKey = contentArgs[1];
        builder.addButtonImage(btnImgId, btnImgKey, p -> {
          p.sendMessage("§aYou clicked image button: §f" + btnImgId);
        });
        displayContent = btnImgKey;
        break;

      case "row":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo create <id> row <elements...>");
          player.sendMessage("§7Format: text:Hello | image:key | button:id:Text");
          return;
        }
        HologramRow row = parseRowElements(contentArgs, player);
        if (row == null) return;
        builder.addRow(row);
        displayContent = row.size() + " element(s)";
        break;

      default:
        player.sendMessage("§cUnknown type: §f" + type);
        player.sendMessage("§7Types: text, image, button, buttonimage, row");
        return;
    }

    builder.spawn();
    player.sendMessage("§aCreated " + type + " hologram §f" + id + "§a: §r" + displayContent);
  }

  // ========== Demo Commands ==========

  @Subcommand("demo timer")
  @Syntax("[id]")
  @CommandCompletion("@nothing")
  @Description("Demo: Auto-updating timer hologram")
  public void demoTimer(Player player, @Optional String id) {
    if (id == null || id.isEmpty()) {
      id = "demo-timer";
    }

    AtomicInteger seconds = new AtomicInteger(0);

    HoloAPI.create(id)
        .at(getBlockCenteredLocation(player))
        .addText("&e&lTimer")
        .addText("&f0:00")
        .updateEvery(20, holo -> {
          int secs = seconds.incrementAndGet();
          int mins = secs / 60;
          int remainingSecs = secs % 60;
          holo.setRow(1, String.format("&f%d:%02d", mins, remainingSecs));
        })
        .persistent(true)
        .spawn();

    player.sendMessage("§aCreated timer demo: §f" + id);
  }

  @Subcommand("demo menu")
  @Syntax("[id]")
  @CommandCompletion("@nothing")
  @Description("Demo: Interactive menu with pagination")
  public void demoMenu(Player player, @Optional String id) {
    if (id == null || id.isEmpty()) {
      id = "demo-menu";
    }

    AtomicInteger page = new AtomicInteger(1);
    String holoId = id;

    HoloAPI.create(id)
        .at(getBlockCenteredLocation(player))
        .addText("&6&lInteractive Menu")
        .addText("")
        .addRow(row -> row
            .button("prev", "&c[<]", p -> {
              int newPage = Math.max(1, page.decrementAndGet());
              Hologram holo = HoloAPI.get(holoId);
              if (holo != null) {
                holo.setRow(3, "&7Page " + newPage + "/3");
                hologramManager.refresh(holo);
              }
              p.sendMessage("§7Page: " + newPage);
            })
            .space(2)
            .text("&7Page 1/3")
            .space(2)
            .button("next", "&a[>]", p -> {
              int newPage = Math.min(3, page.incrementAndGet());
              Hologram holo = HoloAPI.get(holoId);
              if (holo != null) {
                holo.setRow(3, "&7Page " + newPage + "/3");
                hologramManager.refresh(holo);
              }
              p.sendMessage("§7Page: " + newPage);
            })
        )
        .addText("")
        .addButton("action", "&b[Do Something]", p -> {
          p.sendMessage("§bAction performed on page " + page.get() + "!");
        })
        .persistent(true)
        .spawn();

    player.sendMessage("§aCreated menu demo: §f" + id);
  }

  @Subcommand("demo showcase")
  @Syntax("[id]")
  @CommandCompletion("@nothing")
  @Description("Demo: Showcase hologram with all features")
  public void demoShowcase(Player player, @Optional String id) {
    if (id == null || id.isEmpty()) {
      id = "demo-showcase";
    }

    String holoId = id;

    HoloAPI.create(id)
        .at(getBlockCenteredLocation(player).add(0, 0.5, 0))
        .addText("&6&l✦ Hologram API ✦")
        .addText("&7Showcase Demo")
        .addText("")
        .addText("&fFeatures:")
        .addText("&a• Text & Images")
        .addText("&a• Clickable Buttons")
        .addText("&a• Auto-Updates")
        .addText("&a• Per-Player Support")
        .addText("")
        .addRow(row -> row
            .button("info", "&e[Info]", p -> {
              p.sendMessage("§eHologram ID: §f" + holoId);
              p.sendMessage("§eLocation: §f" + p.getLocation().toVector());
            })
            .space(2)
            .button("despawn", "&c[Remove]", p -> {
              HoloAPI.despawn(holoId);
              p.sendMessage("§cRemoved hologram");
            })
        )
        .scale(1.2f)
        .billboard(Display.Billboard.CENTER)
        .persistent(true)
        .spawn();

    player.sendMessage("§aCreated showcase demo: §f" + id);
  }

  // ========== Management Commands ==========

  @Subcommand("remove")
  @Syntax("<id>")
  @CommandCompletion("@holograms @nothing")
  @Description("Remove a hologram by ID")
  public void remove(Player player, String id) {
    if (id == null || id.isEmpty()) {
      player.sendMessage("§cUsage: /holo remove <id>");
      return;
    }

    if (HoloAPI.get(id) != null) {
      HoloAPI.despawn(id);
      player.sendMessage("§aRemoved hologram: §f" + id);
    } else {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
    }
  }

  @Subcommand("removeall")
  @Description("Remove all active holograms")
  public void removeAll(Player player) {
    int count = hologramManager.getAllActive().size();
    HoloAPI.despawnAll();
    player.sendMessage("§aRemoved §f" + count + "§a hologram(s)");
  }

  @Subcommand("list")
  @Description("List all active holograms")
  public void list(Player player) {
    var activeHolograms = hologramManager.getAllActive();
    if (activeHolograms.isEmpty()) {
      player.sendMessage("§7No active holograms");
      return;
    }

    player.sendMessage("§6Active Holograms (§f" + activeHolograms.size() + "§6):");
    for (Hologram holo : activeHolograms) {
      StringBuilder flags = new StringBuilder();
      if (holo.isPersistent()) flags.append(" §a[P]");
      if (holo.isPerPlayer()) flags.append(" §b[PP]");
      if (holo.hasUpdateTask()) flags.append(" §e[U]");

      player.sendMessage("§7• §f" + holo.getId() + flags);
    }
    player.sendMessage("§7Flags: §a[P]§7=Persistent §b[PP]§7=Per-Player §e[U]§7=Updating");
  }

  @Subcommand("info")
  @Syntax("<id>")
  @CommandCompletion("@holograms @nothing")
  @Description("Get detailed info about a hologram")
  public void info(Player player, String id) {
    if (id == null || id.isEmpty()) {
      player.sendMessage("§cUsage: /holo info <id>");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    player.sendMessage("§6Hologram Info: §f" + id);
    player.sendMessage("§7Location: §f" + formatLocation(holo.getLocation()));
    player.sendMessage("§7Rows: §f" + holo.getRowCount());
    player.sendMessage("§7Buttons: §f" + holo.getAllButtons().size());
    player.sendMessage("§7Scale: §f" + holo.getScale());
    player.sendMessage("§7Billboard: §f" + holo.getBillboard().name());
    player.sendMessage("§7Persistent: §f" + holo.isPersistent());
    player.sendMessage("§7Per-Player: §f" + holo.isPerPlayer());
    player.sendMessage("§7Has Updates: §f" + holo.hasUpdateTask());
  }

  @Subcommand("tp")
  @Syntax("<id>")
  @CommandCompletion("@holograms @nothing")
  @Description("Teleport to a hologram")
  public void teleport(Player player, String id) {
    if (id == null || id.isEmpty()) {
      player.sendMessage("§cUsage: /holo tp <id>");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    if (holo.getLocation() == null) {
      player.sendMessage("§cHologram has no location set");
      return;
    }

    player.teleport(holo.getLocation());
    player.sendMessage("§aTeleported to hologram: §f" + id);
  }

  // ========== Modify Commands ==========

  @Subcommand("scale")
  @Syntax("<id> <scale>")
  @CommandCompletion("@holograms @nothing")
  @Description("Change hologram scale")
  public void scale(Player player, String id, Float scale) {
    if (id == null || scale == null) {
      player.sendMessage("§cUsage: /holo scale <id> <scale>");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    holo.setScale(scale);
    hologramManager.refresh(holo);
    player.sendMessage("§aSet scale to §f" + scale + "§a for: §f" + id);
  }

  @Subcommand("billboard")
  @Syntax("<id> <type>")
  @CommandCompletion("@holograms @billboards")
  @Description("Change hologram billboard type")
  public void billboard(Player player, String id, String type) {
    if (id == null || type == null) {
      player.sendMessage("§cUsage: /holo billboard <id> <type>");
      player.sendMessage("§7Types: FIXED, VERTICAL, HORIZONTAL, CENTER");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    Display.Billboard billboard;
    try {
      billboard = Display.Billboard.valueOf(type.toUpperCase());
    } catch (IllegalArgumentException e) {
      player.sendMessage("§cInvalid billboard type: §f" + type);
      player.sendMessage("§7Valid types: FIXED, VERTICAL, HORIZONTAL, CENTER");
      return;
    }

    holo.setBillboard(billboard);
    hologramManager.refresh(holo);
    player.sendMessage("§aSet billboard to §f" + billboard.name() + "§a for: §f" + id);
  }

  @Subcommand("move")
  @Syntax("<id>")
  @CommandCompletion("@holograms")
  @Description("Move hologram to your current location")
  public void move(Player player, String id) {
    if (id == null || id.isEmpty()) {
      player.sendMessage("§cUsage: /holo move <id>");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    // Need to despawn and respawn to move
    HologramManager manager = hologramManager;
    manager.despawn(id);
    holo.setLocation(getBlockCenteredLocation(player));
    manager.spawn(holo);

    player.sendMessage("§aMoved hologram: §f" + id);
  }

  @Subcommand("addline")
  @Syntax("<id> <type> <content...>")
  @CommandCompletion("@holograms @hologramTypes @nothing")
  @Description("Add a line. Types: text, image, button, buttonimage, row")
  public void addLine(Player player, String id, String type, @Optional String[] contentArgs) {
    if (id == null || type == null) {
      player.sendMessage("§cUsage: /holo addline <id> <type> <content...>");
      player.sendMessage("§7Types: text, image, button, buttonimage, row");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    HologramRow newRow;
    String displayContent;

    switch (type.toLowerCase()) {
      case "text":
        String text = contentArgs != null && contentArgs.length > 0
            ? String.join(" ", contentArgs)
            : "";
        newRow = HologramRow.text(text);
        displayContent = text.replace("&", "§");
        break;

      case "image":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo addline <id> image <imageKey>");
          return;
        }
        String imageKey = contentArgs[0];
        newRow = HologramRow.image(imageKey);
        displayContent = imageKey;
        break;

      case "button":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo addline <id> button <buttonId> <text...>");
          return;
        }
        String btnId = contentArgs[0];
        String btnText = String.join(" ", java.util.Arrays.copyOfRange(contentArgs, 1, contentArgs.length));
        newRow = new HologramRow();
        newRow.addButton(btnId, btnText, p -> {
          p.sendMessage("§aYou clicked: §f" + btnText);
        });
        displayContent = btnText.replace("&", "§");
        break;

      case "buttonimage":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo addline <id> buttonimage <buttonId> <imageKey>");
          return;
        }
        String btnImgId = contentArgs[0];
        String btnImgKey = contentArgs[1];
        newRow = new HologramRow();
        newRow.addButtonImage(btnImgId, btnImgKey, p -> {
          p.sendMessage("§aYou clicked image button: §f" + btnImgId);
        });
        displayContent = btnImgKey;
        break;

      case "row":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo addline <id> row <elements...>");
          player.sendMessage("§7Format: text:Hello | image:key | button:id:Text");
          return;
        }
        newRow = parseRowElements(contentArgs, player);
        if (newRow == null) return;
        displayContent = newRow.size() + " element(s)";
        break;

      default:
        player.sendMessage("§cUnknown type: §f" + type);
        player.sendMessage("§7Types: text, image, button, buttonimage, row");
        return;
    }

    holo.addRow(newRow);
    hologramManager.refresh(holo);

    player.sendMessage("§aAdded " + type + " line to §f" + id + "§a: §r" + displayContent);
  }

  @Subcommand("setline")
  @Syntax("<id> <lineIndex> <type> <content...>")
  @CommandCompletion("@holograms @nothing @hologramTypes @nothing")
  @Description("Set a specific line. Types: text, image, button, buttonimage, row")
  public void setLine(Player player, String id, Integer lineIndex, String type, String[] contentArgs) {
    if (id == null || lineIndex == null || type == null) {
      player.sendMessage("§cUsage: /holo setline <id> <lineIndex> <type> <content...>");
      player.sendMessage("§7Types: text, image, button, buttonimage, row");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    if (lineIndex < 0 || lineIndex >= holo.getRowCount()) {
      player.sendMessage("§cInvalid line index. Hologram has §f" + holo.getRowCount() + "§c lines (0-" + (holo.getRowCount() - 1) + ")");
      return;
    }

    HologramRow newRow;
    String displayContent;

    switch (type.toLowerCase()) {
      case "text":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo setline <id> <lineIndex> text <text...>");
          return;
        }
        String text = String.join(" ", contentArgs);
        newRow = HologramRow.text(text);
        displayContent = text.replace("&", "§");
        break;

      case "image":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo setline <id> <lineIndex> image <imageKey>");
          return;
        }
        String imageKey = contentArgs[0];
        newRow = HologramRow.image(imageKey);
        displayContent = imageKey;
        break;

      case "button":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo setline <id> <lineIndex> button <buttonId> <text...>");
          return;
        }
        String btnId = contentArgs[0];
        String btnText = String.join(" ", java.util.Arrays.copyOfRange(contentArgs, 1, contentArgs.length));
        newRow = new HologramRow();
        newRow.addButton(btnId, btnText, p -> {
          p.sendMessage("§aYou clicked: §f" + btnText);
        });
        displayContent = btnText.replace("&", "§");
        break;

      case "buttonimage":
        if (contentArgs == null || contentArgs.length < 2) {
          player.sendMessage("§cUsage: /holo setline <id> <lineIndex> buttonimage <buttonId> <imageKey>");
          return;
        }
        String btnImgId = contentArgs[0];
        String btnImgKey = contentArgs[1];
        newRow = new HologramRow();
        newRow.addButtonImage(btnImgId, btnImgKey, p -> {
          p.sendMessage("§aYou clicked image button: §f" + btnImgId);
        });
        displayContent = btnImgKey;
        break;

      case "row":
        if (contentArgs == null || contentArgs.length == 0) {
          player.sendMessage("§cUsage: /holo setline <id> <lineIndex> row <elements...>");
          player.sendMessage("§7Format: text:Hello | image:key | button:id:Text");
          return;
        }
        newRow = parseRowElements(contentArgs, player);
        if (newRow == null) return;
        displayContent = newRow.size() + " element(s)";
        break;

      default:
        player.sendMessage("§cUnknown type: §f" + type);
        player.sendMessage("§7Types: text, image, button, buttonimage, row");
        return;
    }

    holo.setRow(lineIndex, newRow);
    hologramManager.refresh(holo);

    player.sendMessage("§aSet line §f" + lineIndex + "§a of §f" + id + "§a to " + type + ": §r" + displayContent);
  }

  @Subcommand("removeline")
  @Syntax("<id> <lineIndex>")
  @CommandCompletion("@holograms @nothing")
  @Description("Remove a line from a hologram")
  public void removeLine(Player player, String id, Integer lineIndex) {
    if (id == null || lineIndex == null) {
      player.sendMessage("§cUsage: /holo removeline <id> <lineIndex>");
      return;
    }

    Hologram holo = HoloAPI.get(id);
    if (holo == null) {
      player.sendMessage("§cNo hologram found with ID: §f" + id);
      return;
    }

    if (lineIndex < 0 || lineIndex >= holo.getRowCount()) {
      player.sendMessage("§cInvalid line index. Hologram has §f" + holo.getRowCount() + "§c lines (0-" + (holo.getRowCount() - 1) + ")");
      return;
    }

    holo.removeRow(lineIndex);
    hologramManager.refresh(holo);

    player.sendMessage("§aRemoved line §f" + lineIndex + "§a from §f" + id);
  }

  // ========== Helper Methods ==========

  private String formatLocation(org.bukkit.Location loc) {
    if (loc == null) return "None";
    return String.format("%s (%.1f, %.1f, %.1f)",
        loc.getWorld() != null ? loc.getWorld().getName() : "null",
        loc.getX(), loc.getY(), loc.getZ());
  }

  /**
   * Gets the block-centered location at the player's position.
   * Centers on the block the player is standing in.
   *
   * @param player The player
   * @return Block-centered location.
   */
  private Location getBlockCenteredLocation(Player player) {
    Location location = player.getLocation().clone().toBlockLocation().add(0, 1.5, 0);
    location.setPitch(0);
    return location;
  }

  /**
   * Parses row elements from command arguments.
   * Format: text:Hello | image:key | button:id:Text | buttonimage:id:key | space:2
   *
   * @param elementArgs The command arguments
   * @param player The player for error messages
   * @return The parsed HologramRow, or null if no valid elements
   */
  private HologramRow parseRowElements(String[] elementArgs, Player player) {
    String fullInput = String.join(" ", elementArgs);
    String[] elements = fullInput.split("\\|");

    HologramRow row = new HologramRow();
    int elementCount = 0;

    for (String element : elements) {
      element = element.trim();
      if (element.isEmpty()) continue;

      String[] parts = element.split(":", 3);
      String type = parts[0].toLowerCase();

      switch (type) {
        case "text":
          if (parts.length >= 2) {
            row.addText(parts[1]);
            elementCount++;
          }
          break;
        case "image":
          // Format: image:key or image:namespace:key
          if (parts.length >= 3) {
            // Assume format is image:namespace:key
            row.addImage(parts[1] + ":" + parts[2]);
            elementCount++;
          } else if (parts.length >= 2) {
            row.addImage(parts[1]);
            elementCount++;
          }
          break;
        case "button":
          if (parts.length >= 3) {
            String btnId = parts[1];
            String btnText = parts[2];
            row.addButton(btnId, btnText, p -> {
              p.sendMessage("§aYou clicked: §f" + btnText);
            });
            elementCount++;
          }
          break;
        case "buttonimage":
          if (parts.length >= 3) {
            String btnId = parts[1];
            String imgKey = parts[2];
            row.addButtonImage(btnId, imgKey, p -> {
              p.sendMessage("§aYou clicked image button: §f" + btnId);
            });
            elementCount++;
          }
          break;
        case "space":
          if (parts.length >= 2) {
            try {
              int spaces = Integer.parseInt(parts[1]);
              row.addSpace(spaces);
              elementCount++;
            } catch (NumberFormatException ignored) {}
          }
          break;
        default:
          player.sendMessage("§cUnknown element type: §f" + type);
          break;
      }
    }

    if (elementCount == 0) {
      player.sendMessage("§cNo valid elements found. Use format: text:Hello | image:key | button:id:Text");
      return null;
    }

    return row;
  }
}
