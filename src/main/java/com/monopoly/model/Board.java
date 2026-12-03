package com.monopoly.model;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Board {
    public static final int JAIL_POSITION = 10;

    private final List<Tile> tiles;
    private final Map<String, List<Tile>> groups;

    public Board(List<Tile> tiles) {
        this.tiles = List.copyOf(tiles);
        this.groups = tiles.stream()
                .filter(t -> t.getGroup() != null)
                .collect(Collectors.groupingBy(Tile::getGroup));
    }

    public Tile getTile(int position) {
        return tiles.get(Math.floorMod(position, tiles.size()));
    }

    public int size() {
        return tiles.size();
    }

    public List<Tile> getGroup(String group) {
        return groups.getOrDefault(group, List.of());
    }

    public boolean ownsFullGroup(Player player, String group) {
        List<Tile> list = getGroup(group);
        return !list.isEmpty() && list.stream().allMatch(t -> player.equals(t.getOwner()));
    }

    public static Board classicRussian() {
        return new Board(List.of(
                new Tile(0, "Вперёд", TileType.GO),
                new Tile(1, "Житная улица", TileType.STREET, "Коричневая", 60, 2, 50),
                new Tile(2, "Общественная казна", TileType.CHEST),
                new Tile(3, "Нагатинская улица", TileType.STREET, "Коричневая", 60, 4, 50),
                new Tile(4, "Подоходный налог", TileType.TAX, 200),
                new Tile(5, "Рижская железная дорога", TileType.RAILROAD, null, 200, 25, 0),
                new Tile(6, "Варшавское шоссе", TileType.STREET, "Голубая", 100, 6, 50),
                new Tile(7, "Шанс", TileType.CHANCE),
                new Tile(8, "Улица Огарёва", TileType.STREET, "Голубая", 100, 6, 50),
                new Tile(9, "Первая Парковая улица", TileType.STREET, "Голубая", 120, 8, 50),
                new Tile(10, "Тюрьма", TileType.JAIL),
                new Tile(11, "Улица Полянка", TileType.STREET, "Розовая", 140, 10, 100),
                new Tile(12, "Электростанция", TileType.UTILITY, null, 150, 0, 0),
                new Tile(13, "Улица Сретенка", TileType.STREET, "Розовая", 140, 10, 100),
                new Tile(14, "Ростовская набережная", TileType.STREET, "Розовая", 160, 12, 100),
                new Tile(15, "Курская железная дорога", TileType.RAILROAD, null, 200, 25, 0),
                new Tile(16, "Рязанский проспект", TileType.STREET, "Оранжевая", 180, 14, 100),
                new Tile(17, "Общественная казна", TileType.CHEST),
                new Tile(18, "Улица Вавилова", TileType.STREET, "Оранжевая", 180, 14, 100),
                new Tile(19, "Рублёвское шоссе", TileType.STREET, "Оранжевая", 200, 16, 100),
                new Tile(20, "Бесплатная парковка", TileType.FREE_PARKING),
                new Tile(21, "Улица Тверская", TileType.STREET, "Красная", 220, 18, 150),
                new Tile(22, "Шанс", TileType.CHANCE),
                new Tile(23, "Пушкинская улица", TileType.STREET, "Красная", 220, 18, 150),
                new Tile(24, "Площадь Маяковского", TileType.STREET, "Красная", 240, 20, 150),
                new Tile(25, "Казанская железная дорога", TileType.RAILROAD, null, 200, 25, 0),
                new Tile(26, "Улица Грузинский Вал", TileType.STREET, "Жёлтая", 260, 22, 150),
                new Tile(27, "Новинский бульвар", TileType.STREET, "Жёлтая", 260, 22, 150),
                new Tile(28, "Водопровод", TileType.UTILITY, null, 150, 0, 0),
                new Tile(29, "Смоленская площадь", TileType.STREET, "Жёлтая", 280, 24, 150),
                new Tile(30, "Отправляйтесь в тюрьму", TileType.GO_TO_JAIL),
                new Tile(31, "Улица Щусева", TileType.STREET, "Зелёная", 300, 26, 200),
                new Tile(32, "Гоголевский бульвар", TileType.STREET, "Зелёная", 300, 26, 200),
                new Tile(33, "Общественная казна", TileType.CHEST),
                new Tile(34, "Кутузовский проспект", TileType.STREET, "Зелёная", 320, 28, 200),
                new Tile(35, "Ленинградская железная дорога", TileType.RAILROAD, null, 200, 25, 0),
                new Tile(36, "Шанс", TileType.CHANCE),
                new Tile(37, "Улица Малая Бронная", TileType.STREET, "Синяя", 350, 35, 200),
                new Tile(38, "Налог на роскошь", TileType.TAX, 100),
                new Tile(39, "Улица Арбат", TileType.STREET, "Синяя", 400, 50, 200)
        ));
    }
}
