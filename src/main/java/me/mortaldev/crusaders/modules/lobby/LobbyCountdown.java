package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.MainWrapper;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import org.bukkit.Bukkit;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class LobbyCountdown {
  private static final int COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD = 5;
  private final Lobby lobby;
  private volatile ScheduledExecutorService scheduler;

  public LobbyCountdown(Lobby lobby) {
    this.lobby = lobby;
  }

  /** Starts the countdown to match start. Uses ScheduledExecutorService for timing. */
  public synchronized void startCountdown() {
    // Prevent multiple countdowns
    if (scheduler != null && !scheduler.isShutdown()) {
      return;
    }

    scheduler = Executors.newScheduledThreadPool(1);
    AtomicInteger count = new AtomicInteger(MainWrapper.Lobby.countdown());

    // Initial announcement
    announceCountdown(count.get());

    Runnable countdownTask =
        () -> {
          try {
            int remaining = count.decrementAndGet();

            if (remaining > 0) {
              announceCountdown(remaining);
            } else {
              // Countdown finished - start match on main thread
              shutdownScheduler();
              Bukkit.getScheduler().scheduleSyncDelayedTask(Main.getInstance(), lobby::startMatch);
            }
          } catch (Exception e) {
            Main.severe("Error during lobby countdown for lobby " + lobby.getId());
            Main.severe(e.toString());
            shutdownScheduler();
          }
        };

    scheduler.scheduleAtFixedRate(countdownTask, 1, 1, TimeUnit.SECONDS);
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
  public synchronized void stopCountdown() {
    if (scheduler != null && !scheduler.isShutdown()) {
      shutdownScheduler();
      lobby.broadcast("&c&lCountdown Cancelled!&f Not enough players.");
    }
  }

  /** Safely shuts down the scheduler with proper cleanup. */
  public void shutdownScheduler() {
    if (scheduler != null) {
      try {
        scheduler.shutdown();
        if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
          scheduler.shutdownNow();
        }
      } catch (InterruptedException e) {
        scheduler.shutdownNow();
        Thread.currentThread().interrupt();
      }
    }
  }
}
