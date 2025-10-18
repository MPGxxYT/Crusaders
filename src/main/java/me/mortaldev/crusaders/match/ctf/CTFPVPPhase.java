package me.mortaldev.crusaders.match.ctf;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.match.IMatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class CTFPVPPhase implements IMatchPhase<CTFMatch>, ISidebarContext {
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();
  private BukkitTask timerTask;
  private CTFScore redTeamScore = CTFScore.ZERO;
  private CTFScore blueTeamScore = CTFScore.ZERO;
  private FlagStatus redTeamFlag = FlagStatus.SAFE;
  private FlagStatus blueTeamFlag = FlagStatus.SAFE;

  @Override
  public void start(CTFMatch match) {
    prepBoard(match);
    beginTimer(match);
    match.setAllowPVP(true);
  }

  public void prepBoard(CTFMatch match) {
    placeholderData.updateData(Placeholder.MAP_NAME, match.getLobby().getMap().getDisplayName());
    placeholderData.updateData(Placeholder.RED_SCORE, redTeamScore.getText());
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueTeamScore.getText());
    placeholderData.updateData(
        Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
    placeholderData.updateData(
        Placeholder.BLUE_FLAG_STATUS, blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
    match.getLobby().getPlayers().forEach(sidebarGroup::addPlayer);
  }

  public void beginTimer(CTFMatch match) {
    AtomicInteger gameLength = new AtomicInteger(MainConfig.getInstance().getCtfGameLength() * 60);
    timerTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            int remainingSeconds = gameLength.get();

            if (remainingSeconds > 0) {
              if (remainingSeconds % 60 == 0 && remainingSeconds > 60) {
                int minutes = remainingSeconds / 60;
                match
                    .getLobby()
                    .getPlayers()
                    .forEach(
                        p ->
                            p.sendMessage(TextUtil.format("&e" + minutes + " minutes remaining!")));
              } else if (remainingSeconds == 60
                  || remainingSeconds == 30
                  || remainingSeconds <= 10) {
                String timeUnit = remainingSeconds == 60 ? " minute" : " seconds";
                int time = remainingSeconds == 60 ? 1 : remainingSeconds;
                match
                    .getLobby()
                    .getPlayers()
                    .forEach(
                        p ->
                            p.sendMessage(TextUtil.format("&e" + time + timeUnit + " remaining!")));
              }
            }

            if (gameLength.getAndDecrement() <= 0) {
              match.nextPhase();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20);
  }

  @Override
  public void end(CTFMatch match) {
    timerTask.cancel();
  }

  @Override
  public String getContextId() {
    return "ctfpvpphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfPvpSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfPvpSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
