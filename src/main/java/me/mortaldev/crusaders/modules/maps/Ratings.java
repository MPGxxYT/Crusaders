package me.mortaldev.crusaders.modules.maps;

import java.util.HashMap;
import java.util.UUID;

public class Ratings {
  private final HashMap<UUID, Integer> ratings;

  public Ratings() {
    this.ratings = new HashMap<>();
  }

  public HashMap<UUID, Integer> getRatings() {
    return ratings;
  }

  public void addRating(UUID player, int rating) {
    ratings.put(player, rating);
  }

  public void removeRating(UUID player) {
    ratings.remove(player);
  }

  public double getAverageRating() {
    if (ratings.isEmpty()) {
      return 0.0;
    }
    return ratings.values().stream().mapToInt(Integer::intValue).average().orElse(0.0);
  }

  public int getRating(UUID player) {
    return ratings.getOrDefault(player, 0);
  }

  public boolean hasRating(UUID player) {
    return ratings.containsKey(player);
  }
}
