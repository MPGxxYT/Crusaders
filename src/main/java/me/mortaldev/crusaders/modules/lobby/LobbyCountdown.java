package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.MainWrapper;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.atomic.AtomicInteger;

public class LobbyCountdown {
  private static final int COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD = 5;
  private final Lobby lobby;
  private BukkitTask countdownTask;

  public LobbyCountdown(Lobby lobby) {
    this.lobby = lobby;
  }

  /** Starts the countdown to match start. */
  public void startCountdown() {
    // Prevent multiple countdowns
    if (countdownTask != null && !countdownTask.isCancelled()) {
      return;
    }

    AtomicInteger count = new AtomicInteger(MainWrapper.Lobby.countdown());

    // Initial announcement
    announceCountdown(count.get());

    Runnable countdownRunnable =
        () -> {
          try {
            int remaining = count.decrementAndGet();

            if (remaining > 0) {
              announceCountdown(remaining);
            } else {
              // Countdown finished - start match on main thread
              shutdownCountdown();
              lobby.startMatch();
            }
          } catch (Exception e) {
            Main.severe("Error during lobby countdown for lobby " + lobby.getId());
            Main.severe(e.toString());
            shutdownCountdown();
          }
        };

    countdownTask =
        Bukkit.getScheduler().runTaskTimer(Main.getInstance(), countdownRunnable, 20L, 20L);
  }

  /**
   * Announces the countdown to players based on the remaining time.
   *
   * @param remaining Seconds remaining in countdown
   */
  private void announceCountdown(int remaining) {
    String message = "&6Starting in " + remaining + " seconds!";
    lobby.getSidebarGroup().updateAll(Placeholder.UPDATING_MESSAGE, message);

    // Announce every second when <= 5 seconds, every 10 seconds otherwise
    boolean shouldAnnounce =
        remaining <= COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD || remaining % 10 == 0;

    if (shouldAnnounce) {
      lobby.broadcast(message);
    }
  }

  /** Stops the countdown if it's running. Announces cancellation to players. */
  public void stopCountdown() {
    if (countdownTask != null && !countdownTask.isCancelled()) {
      shutdownCountdown();
      lobby.broadcast("&c&lCountdown Cancelled!&f Not enough players.");
    }
  }

  /** Safely shuts down the scheduler with proper cleanup. */
  public void shutdownCountdown() {
    if (countdownTask != null) {
      try {
        countdownTask.cancel();
      } catch (Exception e) {
        Main.severe("Failed to cancel countdown task for lobby: " + lobby.getId());
        Main.severe(e.toString());
      }
    }
  }
}
