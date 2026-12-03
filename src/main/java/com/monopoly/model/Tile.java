package com.monopoly.model;

public class Tile {
    private final int position;
    private final String name;
    private final TileType type;
    private final String group;
    private final int price;
    private final int baseRent;
    private final int houseCost;

    private Player owner;
    private int houses;
    private boolean mortgaged;

    public Tile(int position, String name, TileType type) {
        this(position, name, type, null, 0, 0, 0);
    }

    public Tile(int position, String name, TileType type, int taxAmount) {
        this(position, name, type, null, 0, taxAmount, 0);
    }

    public Tile(int position, String name, TileType type, String group, int price, int baseRent, int houseCost) {
        this.position = position;
        this.name = name;
        this.type = type;
        this.group = group;
        this.price = price;
        this.baseRent = baseRent;
        this.houseCost = houseCost;
    }

    public boolean isBuyable() {
        return type == TileType.STREET || type == TileType.RAILROAD || type == TileType.UTILITY;
    }

    public int calculateRent(Board board, int diceTotal) {
        if (type == TileType.TAX) {
            return baseRent;
        }
        if (owner == null || mortgaged) {
            return 0;
        }
        if (type == TileType.RAILROAD) {
            long count = owner.getTiles().stream()
                    .filter(t -> t.getType() == TileType.RAILROAD)
                    .count();
            return 25 * (1 << Math.max(0, (int) count - 1));
        }
        if (type == TileType.UTILITY) {
            long count = owner.getTiles().stream()
                    .filter(t -> t.getType() == TileType.UTILITY)
                    .count();
            return diceTotal * (count >= 2 ? 10 : 4);
        }
        if (houses > 0) {
            return baseRent * (1 + houses * 4);
        }
        return board.ownsFullGroup(owner, group) ? baseRent * 2 : baseRent;
    }

    public int getPosition() {
        return position;
    }

    public String getName() {
        return name;
    }

    public TileType getType() {
        return type;
    }

    public String getGroup() {
        return group;
    }

    public int getPrice() {
        return price;
    }

    public int getMortgageValue() {
        return price / 2;
    }

    public int getUnmortgageCost() {
        return (int) Math.round(getMortgageValue() * 1.1);
    }

    public int getHouseCost() {
        return houseCost;
    }

    public Player getOwner() {
        return owner;
    }

    public void setOwner(Player owner) {
        this.owner = owner;
    }

    public int getHouses() {
        return houses;
    }

    public void setHouses(int houses) {
        this.houses = houses;
    }

    public boolean isMortgaged() {
        return mortgaged;
    }

    public void setMortgaged(boolean mortgaged) {
        this.mortgaged = mortgaged;
    }

    public void reset() {
        this.owner = null;
        this.houses = 0;
        this.mortgaged = false;
    }
}
