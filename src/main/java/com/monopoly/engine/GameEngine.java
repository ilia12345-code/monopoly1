package com.monopoly.engine;

import com.monopoly.model.Board;
import com.monopoly.model.Card;
import com.monopoly.model.Card.CardType;
import com.monopoly.model.Deck;
import com.monopoly.model.Player;
import com.monopoly.model.Tile;
import com.monopoly.model.TileType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class GameEngine {
    public static final int STARTING_CASH = 1500;
    public static final int GO_SALARY = 200;
    public static final int JAIL_FINE = 50;

    private final Random random;
    private final Board board;
    private final List<Player> players;
    private final Deck<Card> chanceDeck;
    private final Deck<Card> chestDeck;
    private final List<String> events = new ArrayList<>();
    private final int maxTurns;

    private int currentIndex = 0;
    private int turn = 1;
    private TurnPhase phase = TurnPhase.ROLL;
    private Tile pendingTile;
    private boolean extraTurn;
    private Player winner;

    public GameEngine(long seed, List<String> playerNames, int maxTurns) {
        if (playerNames.size() < 2 || playerNames.size() > 8) {
            throw new IllegalArgumentException("Нужно от 2 до 8 игроков");
        }
        this.random = new Random(seed);
        this.board = Board.classicRussian();
        this.chanceDeck = new Deck<>(List.of(
                new Card("Отправляйтесь на поле «Вперёд»", CardType.MOVE_TO, 0),
                new Card("Отправляйтесь на Площадь Маяковского", CardType.MOVE_TO, 24),
                new Card("Дивиденды банка $50", CardType.GAIN_MONEY, 50),
                new Card("Бесплатное освобождение из тюрьмы", CardType.JAIL_FREE, 0),
                new Card("Отправляйтесь в тюрьму", CardType.GO_TO_JAIL, 10),
                new Card("Штраф за скорость $15", CardType.PAY_MONEY, 15),
                new Card("Отправляйтесь на Улицу Арбат", CardType.MOVE_TO, 39),
                new Card("Срок ссуды истёк: получите $150", CardType.GAIN_MONEY, 150)
        ), random);
        this.chestDeck = new Deck<>(List.of(
                new Card("Ошибка банка: получите $200", CardType.GAIN_MONEY, 200),
                new Card("Оплата врача: заплатите $50", CardType.PAY_MONEY, 50),
                new Card("Продажа акций: получите $50", CardType.GAIN_MONEY, 50),
                new Card("Бесплатное освобождение из тюрьмы", CardType.JAIL_FREE, 0),
                new Card("Отправляйтесь в тюрьму", CardType.GO_TO_JAIL, 10),
                new Card("Возврат налога: получите $20", CardType.GAIN_MONEY, 20),
                new Card("Оплата лечения $100", CardType.PAY_MONEY, 100),
                new Card("Наследство $100", CardType.GAIN_MONEY, 100)
        ), random);
        this.maxTurns = maxTurns;
        this.players = playerNames.stream()
                .map(name -> new Player(name, STARTING_CASH))
                .toList();
        log(getCurrentPlayer().getName() + " начинает ход");
    }

    public Board getBoard() {
        return board;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public List<Player> getRanking() {
        return players.stream()
                .sorted(Comparator.comparingInt(Player::getNetWorth).reversed().thenComparing(Player::getName))
                .toList();
    }

    public Player getCurrentPlayer() {
        return players.get(currentIndex);
    }

    public int getTurn() {
        return turn;
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = phase;
    }

    public Optional<Tile> getPendingTile() {
        return Optional.ofNullable(pendingTile);
    }

    public void setPendingTile(Tile pendingTile) {
        this.pendingTile = pendingTile;
    }

    public List<String> getEvents() {
        return Collections.unmodifiableList(events);
    }

    public Optional<Player> getWinner() {
        return Optional.ofNullable(winner);
    }

    public boolean isGameOver() {
        return phase == TurnPhase.GAME_OVER;
    }

    public void payJailFine() {
        requirePhase(TurnPhase.ROLL);
        Player player = getCurrentPlayer();
        if (!player.isInJail() || player.getCash() < JAIL_FINE) {
            throw new InvalidMoveException("Нельзя оплатить штраф за тюрьму");
        }
        player.subtractCash(JAIL_FINE);
        player.setInJail(false);
        log(player.getName() + " заплатил штраф $50 и вышел из тюрьмы");
    }

    public void useJailCard() {
        requirePhase(TurnPhase.ROLL);
        Player player = getCurrentPlayer();
        if (!player.isInJail() || player.getJailFreeCards() <= 0) {
            throw new InvalidMoveException("Нет карты освобождения");
        }
        player.useJailFreeCard();
        player.setInJail(false);
        log(player.getName() + " вышел из тюрьмы по карте освобождения");
    }

    public int roll() {
        requirePhase(TurnPhase.ROLL);
        Player player = getCurrentPlayer();
        int d1 = random.nextInt(6) + 1;
        int d2 = random.nextInt(6) + 1;
        int total = d1 + d2;
        boolean doubles = d1 == d2;
        log(player.getName() + " выбросил " + d1 + " + " + d2 + " = " + total + (doubles ? " (дубль)" : ""));

        if (player.isInJail()) {
            if (doubles) {
                player.setInJail(false);
                extraTurn = false;
                log(player.getName() + " вышел из тюрьмы по дублю");
                moveSteps(player, total);
            } else {
                player.addJailTurn();
                if (player.getJailTurns() >= 3) {
                    if (charge(player, JAIL_FINE, null)) {
                        player.setInJail(false);
                        log(player.getName() + " заплатил обязательный штраф $50");
                        moveSteps(player, total);
                    }
                } else {
                    extraTurn = false;
                    phase = TurnPhase.END;
                }
            }
            return total;
        }

        if (doubles) {
            player.setDoublesCount(player.getDoublesCount() + 1);
            if (player.getDoublesCount() >= 3) {
                sendToJail(player, "3 дубля подряд");
                extraTurn = false;
                phase = TurnPhase.END;
                return total;
            }
            extraTurn = true;
        } else {
            player.setDoublesCount(0);
            extraTurn = false;
        }

        moveSteps(player, total);
        return total;
    }

    public void buy() {
        requirePhase(TurnPhase.BUY);
        Player player = getCurrentPlayer();
        if (pendingTile == null || pendingTile.getOwner() != null || player.getCash() < pendingTile.getPrice()) {
            throw new InvalidMoveException("Покупка невозможна");
        }
        player.subtractCash(pendingTile.getPrice());
        pendingTile.setOwner(player);
        player.addTile(pendingTile);
        log(player.getName() + " купил «" + pendingTile.getName() + "» за $" + pendingTile.getPrice());
        pendingTile = null;
        phase = TurnPhase.END;
    }

    public void decline() {
        requirePhase(TurnPhase.BUY);
        if (pendingTile == null) {
            throw new InvalidMoveException("Нет участка для отказа");
        }
        log(getCurrentPlayer().getName() + " отказался от «" + pendingTile.getName() + "»");
        pendingTile = null;
        phase = TurnPhase.END;
    }

    public void buildHouse(Tile street) {
        requirePhase(TurnPhase.END);
        Player player = getCurrentPlayer();
        if (street.getType() != TileType.STREET || !player.equals(street.getOwner())) {
            throw new InvalidMoveException("Улица не принадлежит игроку");
        }
        if (!board.ownsFullGroup(player, street.getGroup())) {
            throw new InvalidMoveException("Нужна вся цветовая группа");
        }
        List<Tile> group = board.getGroup(street.getGroup());
        if (group.stream().anyMatch(Tile::isMortgaged)) {
            throw new InvalidMoveException("В группе есть заложенная улица");
        }
        int minHouses = group.stream().mapToInt(Tile::getHouses).min().orElse(0);
        if (street.getHouses() >= 5 || street.getHouses() > minHouses) {
            throw new InvalidMoveException("Нельзя построить дом на этой улице");
        }
        if (player.getCash() < street.getHouseCost()) {
            throw new InvalidMoveException("Недостаточно денег на строительство");
        }
        player.subtractCash(street.getHouseCost());
        street.setHouses(street.getHouses() + 1);
        log(player.getName() + " построил дом на «" + street.getName() + "» (уровень " + street.getHouses() + ")");
    }

    public void mortgage(Tile tile) {
        requirePhase(TurnPhase.END);
        Player player = getCurrentPlayer();
        if (!player.equals(tile.getOwner()) || tile.isMortgaged()) {
            throw new InvalidMoveException("Залог невозможен");
        }
        if (tile.getGroup() != null && board.getGroup(tile.getGroup()).stream().anyMatch(t -> t.getHouses() > 0)) {
            throw new InvalidMoveException("Сначала продайте дома в этой группе");
        }
        tile.setMortgaged(true);
        player.addCash(tile.getMortgageValue());
        log(player.getName() + " заложил «" + tile.getName() + "» за $" + tile.getMortgageValue());
    }

    public void unmortgage(Tile tile) {
        requirePhase(TurnPhase.END);
        Player player = getCurrentPlayer();
        if (!player.equals(tile.getOwner()) || !tile.isMortgaged()) {
            throw new InvalidMoveException("Участок не в залоге");
        }
        int cost = tile.getUnmortgageCost();
        if (player.getCash() < cost) {
            throw new InvalidMoveException("Недостаточно денег для выкупа");
        }
        player.subtractCash(cost);
        tile.setMortgaged(false);
        log(player.getName() + " выкупил «" + tile.getName() + "» за $" + cost);
    }

    public void endTurn() {
        requirePhase(TurnPhase.END);
        Player current = getCurrentPlayer();

        if (extraTurn && !current.isInJail() && !current.isBankrupt()) {
            extraTurn = false;
            phase = TurnPhase.ROLL;
            return;
        }

        current.setDoublesCount(0);
        extraTurn = false;

        if (checkWin()) {
            return;
        }
        if (turn >= maxTurns) {
            winner = getRanking().get(0);
            phase = TurnPhase.GAME_OVER;
            log(winner.getName() + " победил по капиталу (лимит ходов)");
            return;
        }

        for (int i = 1; i <= players.size(); i++) {
            int next = (currentIndex + i) % players.size();
            if (!players.get(next).isBankrupt()) {
                currentIndex = next;
                break;
            }
        }
        turn++;
        phase = TurnPhase.ROLL;
        log(getCurrentPlayer().getName() + " начинает ход");
    }

    public void runAutoGame() {
        while (!isGameOver()) {
            Player player = getCurrentPlayer();
            if (phase == TurnPhase.ROLL) {
                if (player.isInJail()) {
                    if (player.getJailFreeCards() > 0) {
                        useJailCard();
                    } else if (player.getCash() >= 200) {
                        payJailFine();
                    }
                }
                roll();
            }
            if (phase == TurnPhase.BUY) {
                if (pendingTile != null && player.getCash() >= pendingTile.getPrice()) {
                    buy();
                } else {
                    decline();
                }
            }
            if (phase == TurnPhase.END) {
                endTurn();
            }
        }
    }

    private void moveSteps(Player player, int steps) {
        int from = player.getPosition();
        int to = Math.floorMod(from + steps, board.size());
        boolean passedGo = from + steps >= board.size();
        player.setPosition(to);

        Tile tile = board.getTile(to);
        log(player.getName() + " перешёл на #" + to + " «" + tile.getName() + "»");
        if (passedGo) {
            player.addCash(GO_SALARY);
            log(player.getName() + " прошёл «Вперёд» и получил $" + GO_SALARY);
        }
        handleLanding(player, tile, steps);
    }

    private void moveTo(Player player, int target, int diceTotal) {
        int from = player.getPosition();
        player.setPosition(target);
        Tile tile = board.getTile(target);
        log(player.getName() + " перешёл на #" + target + " «" + tile.getName() + "»");
        if (target <= from) {
            player.addCash(GO_SALARY);
            log(player.getName() + " прошёл «Вперёд» и получил $" + GO_SALARY);
        }
        handleLanding(player, tile, diceTotal);
    }

    private void handleLanding(Player player, Tile tile, int diceTotal) {
        if (tile.isBuyable()) {
            if (tile.getOwner() == null) {
                if (player.getCash() >= tile.getPrice()) {
                    pendingTile = tile;
                    phase = TurnPhase.BUY;
                } else {
                    phase = TurnPhase.END;
                }
                return;
            }
            if (!player.equals(tile.getOwner()) && !tile.isMortgaged()) {
                int rent = tile.calculateRent(board, diceTotal);
                if (rent > 0 && charge(player, rent, tile.getOwner())) {
                    log(player.getName() + " заплатил аренду $" + rent + " игроку " + tile.getOwner().getName());
                }
            }
            if (!isGameOver()) {
                phase = TurnPhase.END;
            }
            return;
        }

        if (tile.getType() == TileType.TAX) {
            if (charge(player, tile.calculateRent(board, diceTotal), null)) {
                log(player.getName() + " оплатил налог $" + tile.calculateRent(board, diceTotal));
                phase = TurnPhase.END;
            }
            return;
        }

        if (tile.getType() == TileType.CHANCE || tile.getType() == TileType.CHEST) {
            Deck<Card> deck = tile.getType() == TileType.CHANCE ? chanceDeck : chestDeck;
            Card card = deck.draw();
            deck.putBack(card);
            log(player.getName() + " вытянул карту: «" + card.text() + "»");
            switch (card.type()) {
                case GAIN_MONEY -> {
                    player.addCash(card.value());
                    phase = TurnPhase.END;
                }
                case PAY_MONEY -> {
                    if (charge(player, card.value(), null)) {
                        phase = TurnPhase.END;
                    }
                }
                case MOVE_TO -> moveTo(player, card.value(), diceTotal);
                case GO_TO_JAIL -> {
                    sendToJail(player, "по карте");
                    extraTurn = false;
                    phase = TurnPhase.END;
                }
                case JAIL_FREE -> {
                    player.addJailFreeCard();
                    phase = TurnPhase.END;
                }
            }
            return;
        }

        if (tile.getType() == TileType.GO_TO_JAIL) {
            sendToJail(player, "клетка «Отправляйтесь в тюрьму»");
            extraTurn = false;
        }
        if (!isGameOver()) {
            phase = TurnPhase.END;
        }
    }

    private void sendToJail(Player player, String reason) {
        player.setPosition(Board.JAIL_POSITION);
        player.setInJail(true);
        player.setDoublesCount(0);
        log(player.getName() + " отправлен в тюрьму (" + reason + ")");
    }

    private boolean charge(Player debtor, int amount, Player creditor) {
        if (debtor.getCash() < amount) {
            for (Tile tile : new ArrayList<>(debtor.getTiles())) {
                if (debtor.getCash() >= amount) {
                    break;
                }
                if (!tile.isMortgaged() && tile.getHouses() == 0) {
                    tile.setMortgaged(true);
                    debtor.addCash(tile.getMortgageValue());
                    log(debtor.getName() + " заложил «" + tile.getName() + "» для оплаты долга");
                }
            }
        }
        if (debtor.getCash() >= amount) {
            debtor.subtractCash(amount);
            if (creditor != null) {
                creditor.addCash(amount);
            }
            return true;
        }
        int rest = Math.max(0, debtor.getCash());
        debtor.subtractCash(rest);
        if (creditor != null) {
            creditor.addCash(rest);
        }
        for (Tile tile : new ArrayList<>(debtor.getTiles())) {
            tile.setHouses(0);
            if (creditor != null) {
                tile.setOwner(creditor);
                creditor.addTile(tile);
            } else {
                tile.reset();
            }
        }
        debtor.clearTiles();
        debtor.setBankrupt(true);
        extraTurn = false;
        pendingTile = null;
        log(debtor.getName() + " обанкротился");
        checkWin();
        return false;
    }

    private boolean checkWin() {
        List<Player> active = players.stream().filter(p -> !p.isBankrupt()).toList();
        if (active.size() <= 1) {
            winner = active.isEmpty() ? null : active.get(0);
            phase = TurnPhase.GAME_OVER;
            if (winner != null) {
                log(winner.getName() + " победил!");
            }
            return true;
        }
        return false;
    }

    private void requirePhase(TurnPhase expected) {
        if (phase == TurnPhase.GAME_OVER) {
            throw new InvalidMoveException("Игра уже завершена");
        }
        if (phase != expected) {
            throw new InvalidMoveException("Нельзя выполнить действие в фазе " + phase);
        }
    }

    private void log(String text) {
        events.add("[Ход " + turn + "] " + text);
    }
}
