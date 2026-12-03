package com.monopoly.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Player {
    private final String name;
    private int cash;
    private int position;
    private boolean inJail;
    private int jailTurns;
    private int doublesCount;
    private boolean bankrupt;
    private int jailFreeCards;
    private final List<Tile> tiles = new ArrayList<>();

    public Player(String name, int startingCash) {
        this.name = name;
        this.cash = startingCash;
    }

    public String getName() {
        return name;
    }

    public int getCash() {
        return cash;
    }

    public void addCash(int amount) {
        cash += amount;
    }

    public void subtractCash(int amount) {
        cash -= amount;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public boolean isInJail() {
        return inJail;
    }

    public void setInJail(boolean inJail) {
        this.inJail = inJail;
        if (!inJail) {
            jailTurns = 0;
        }
    }

    public int getJailTurns() {
        return jailTurns;
    }

    public void addJailTurn() {
        jailTurns++;
    }

    public int getDoublesCount() {
        return doublesCount;
    }

    public void setDoublesCount(int doublesCount) {
        this.doublesCount = doublesCount;
    }

    public boolean isBankrupt() {
        return bankrupt;
    }

    public void setBankrupt(boolean bankrupt) {
        this.bankrupt = bankrupt;
    }

    public int getJailFreeCards() {
        return jailFreeCards;
    }

    public void addJailFreeCard() {
        jailFreeCards++;
    }

    public void useJailFreeCard() {
        jailFreeCards--;
    }

    public List<Tile> getTiles() {
        return Collections.unmodifiableList(tiles);
    }

    public void addTile(Tile tile) {
        if (!tiles.contains(tile)) {
            tiles.add(tile);
        }
    }

    public void clearTiles() {
        tiles.clear();
    }

    public int getNetWorth() {
        if (bankrupt) {
            return 0;
        }
        int propertySum = tiles.stream()
                .mapToInt(t -> (t.isMortgaged() ? t.getMortgageValue() : t.getPrice()) + t.getHouses() * t.getHouseCost())
                .sum();
        return cash + propertySum;
    }
}
