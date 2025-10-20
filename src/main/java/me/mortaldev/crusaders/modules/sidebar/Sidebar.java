package me.mortaldev.crusaders.modules.sidebar;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.scoreboard.*;

public class Sidebar {
  private final String id;
  private final Scoreboard board;
  private final List<String> originalLines;
  private final List<String> lines;
  private Objective objective;
  private PlaceholderData placeholderData;

  public Sidebar(String id, String title, List<String> lines, PlaceholderData placeholderData) {
    this.originalLines = List.copyOf(lines);
    this.lines = new ArrayList<>(lines);
    this.id = id;
    this.board = Bukkit.getScoreboardManager().getNewScoreboard();
    this.placeholderData = placeholderData;
    prepBoard(title);
  }

  private void prepBoard(String title) {
    title = placeholderData.doReplacement(title);
    objective =
        board.registerNewObjective(id, Criteria.DUMMY, TextUtil.format(title), RenderType.INTEGER);
    objective.setDisplaySlot(DisplaySlot.SIDEBAR);
    objective.numberFormat(NumberFormat.blank());
    update(placeholderData);
  }

  public void update(Placeholder placeholder, String string) {
    placeholderData.updateData(placeholder, string);
    doMapReplacement(placeholderData);
  }

  public void update(PlaceholderData data) {
    placeholderData = data;
    doMapReplacement(data);
  }

  public void resetBoard() {
    for (String entry : board.getEntries()) {
      board.resetScores(entry);
    }
  }

  private void doMapReplacement(PlaceholderData data) {
    Map<String, String> replacementMap = data.getReplacementMap();
    for (int i = 0; i < originalLines.size(); i++) {
      String line = originalLines.get(i);
      for (Map.Entry<String, String> entry : replacementMap.entrySet()) {
        line = line.replace(entry.getKey(), entry.getValue());
      }
      lines.set(i, line);
    }
    redrawLines();
  }

  private void redrawLines() {
    resetBoard();
    for (int i = 0; i < lines.size(); i++) {
      objective.getScore(TextUtil.colorize(lines.get(i))).setScore(lines.size() - i);
    }
  }

  public String getId() {
    return id;
  }

  public Scoreboard getBoard() {
    return board;
  }
}
