package me.mortaldev.crusaders.modules.profile;

public class Stats {

  private int kills;
  private int deaths;
  private int damageDealt;
  private int damageTaken;
  private long timePlayed;
  private int assists;
  private int gamesPlayed;
  private int wins;
  private int losses;

  public Stats() {
    this.kills = 0;
    this.deaths = 0;
    this.damageDealt = 0;
    this.damageTaken = 0;
    this.timePlayed = 0;
    this.assists = 0;
    this.gamesPlayed = 0;
    this.wins = 0;
    this.losses = 0;
  }

  public int getKills() {
    return kills;
  }

  public int getDeaths() {
    return deaths;
  }

  public int getDamageDealt() {
    return damageDealt;
  }

  public int getDamageTaken() {
    return damageTaken;
  }

  public long getTimePlayed() {
    return timePlayed;
  }

  public int getAssists() {
    return assists;
  }

  public int getGamesPlayed() {
    return gamesPlayed;
  }

  public int getWins() {
    return wins;
  }

  public int getLosses() {
    return losses;
  }

  public void addKill(int amount) {
    this.kills += amount;
  }

  public void addDeath(int amount) {
    this.deaths += amount;
  }

  public void addDamageDealt(int amount) {
    this.damageDealt += amount;
  }

  public void addDamageTaken(int amount) {
    this.damageTaken += amount;
  }

  public void addTimePlayed(long amount) {
    this.timePlayed += amount;
  }

  public void addAssist(int amount) {
    this.assists += amount;
  }

  public void addGamePlayed(int amount) {
    this.gamesPlayed += amount;
  }

  public void addWin(int amount) {
    this.wins += amount;
  }

  public void addLoss(int amount) {
    this.losses += amount;
  }

  public void removeKill(int amount) {
    this.kills -= amount;
  }

  public void removeDeath(int amount) {
    this.deaths -= amount;
  }

  public void removeDamageDealt(int amount) {
    this.damageDealt -= amount;
  }

  public void removeDamageTaken(int amount) {
    this.damageTaken -= amount;
  }

  public void removeTimePlayed(long amount) {
    this.timePlayed -= amount;
  }

  public void removeAssist(int amount) {
    this.assists -= amount;
  }

  public void removeGamePlayed(int amount) {
    this.gamesPlayed -= amount;
  }

  public void removeWin(int amount) {
    this.wins -= amount;
  }

  public void removeLoss(int amount) {
    this.losses -= amount;
  }
}
