package com.monopoly;

import com.monopoly.engine.GameEngine;
import com.monopoly.engine.InvalidMoveException;
import com.monopoly.engine.TurnPhase;
import com.monopoly.model.Board;
import com.monopoly.model.Card;
import com.monopoly.model.Card.CardType;
import com.monopoly.model.Deck;
import com.monopoly.model.Player;
import com.monopoly.model.Tile;
import com.monopoly.model.TileType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonopolyTest {

    private GameEngine newEngine(long seed) {
        return new GameEngine(seed, List.of("Алиса", "Борис"), 200);
    }

    @Test
    void boardHas40Tiles() {
        Board board = Board.classicRussian();
        assertEquals(40, board.size());
        assertEquals("Вперёд", board.getTile(0).getName());
        assertEquals(TileType.JAIL, board.getTile(10).getType());
        assertEquals("Улица Арбат", board.getTile(39).getName());
    }

    @Test
    void streetRentDoublesOnFullGroup() {
        Board board = Board.classicRussian();
        Player alice = new Player("Алиса", 1500);
        List<Tile> browns = board.getGroup("Коричневая");

        browns.get(0).setOwner(alice);
        alice.addTile(browns.get(0));
        assertEquals(2, browns.get(0).calculateRent(board, 7));

        browns.get(1).setOwner(alice);
        alice.addTile(browns.get(1));
        assertEquals(4, browns.get(0).calculateRent(board, 7));
    }

    @Test
    void streetRentIncreasesWithHouses() {
        Board board = Board.classicRussian();
        Player alice = new Player("Алиса", 1500);
        Tile arbat = board.getTile(39);
        arbat.setOwner(alice);
        alice.addTile(arbat);
        arbat.setHouses(2);
        assertEquals(450, arbat.calculateRent(board, 5));
    }

    @Test
    void railroadRentScalesWithCount() {
        Board board = Board.classicRussian();
        Player bob = new Player("Борис", 1500);
        int[] positions = {5, 15, 25, 35};
        int[] expected = {25, 50, 100, 200};
        for (int i = 0; i < positions.length; i++) {
            Tile rr = board.getTile(positions[i]);
            rr.setOwner(bob);
            bob.addTile(rr);
            assertEquals(expected[i], rr.calculateRent(board, 6));
        }
    }

    @Test
    void utilityRentScalesWithDice() {
        Board board = Board.classicRussian();
        Player bob = new Player("Борис", 1500);
        Tile electric = board.getTile(12);
        Tile water = board.getTile(28);

        electric.setOwner(bob);
        bob.addTile(electric);
        assertEquals(40, electric.calculateRent(board, 10));

        water.setOwner(bob);
        bob.addTile(water);
        assertEquals(100, electric.calculateRent(board, 10));
    }

    @Test
    void genericDeckShufflesDeterministically() {
        List<Card> cards = List.of(
                new Card("A", CardType.GAIN_MONEY, 10),
                new Card("B", CardType.GAIN_MONEY, 20),
                new Card("C", CardType.GAIN_MONEY, 30)
        );
        Deck<Card> d1 = new Deck<>(cards, new Random(55L));
        Deck<Card> d2 = new Deck<>(cards, new Random(55L));

        Card first = d1.draw();
        assertEquals(first, d2.draw());
        d1.putBack(first);
        assertEquals(3, d1.size());
    }

    @Test
    void buyAndDeclineProperty() {
        GameEngine engine = newEngine(1L);
        Tile street = engine.getBoard().getTile(6);
        engine.setPendingTile(street);
        engine.setPhase(TurnPhase.BUY);
        engine.buy();

        assertEquals(engine.getCurrentPlayer(), street.getOwner());
        assertEquals(1400, engine.getCurrentPlayer().getCash());

        Tile next = engine.getBoard().getTile(8);
        engine.setPendingTile(next);
        engine.setPhase(TurnPhase.BUY);
        engine.decline();
        assertNull(next.getOwner());
    }

    @Test
    void passingGoAddsSalary() {
        GameEngine engine = newEngine(1L);
        Player alice = engine.getCurrentPlayer();
        alice.setPosition(38);
        engine.roll();
        if (!alice.isInJail()) {
            assertTrue(engine.getEvents().stream().anyMatch(e -> e.contains("Вперёд")));
        }
    }

    @Test
    void evenBuildingRule() {
        GameEngine engine = newEngine(2L);
        Player alice = engine.getCurrentPlayer();
        List<Tile> browns = engine.getBoard().getGroup("Коричневая");
        browns.forEach(t -> {
            t.setOwner(alice);
            alice.addTile(t);
        });
        engine.setPhase(TurnPhase.END);

        engine.buildHouse(browns.get(0));
        assertEquals(1, browns.get(0).getHouses());
        assertThrows(InvalidMoveException.class, () -> engine.buildHouse(browns.get(0)));

        engine.buildHouse(browns.get(1));
        assertEquals(1, browns.get(1).getHouses());
    }

    @Test
    void mortgageAndUnmortgage() {
        GameEngine engine = newEngine(3L);
        Player alice = engine.getCurrentPlayer();
        Tile rr = engine.getBoard().getTile(5);
        rr.setOwner(alice);
        alice.addTile(rr);
        engine.setPhase(TurnPhase.END);

        engine.mortgage(rr);
        assertTrue(rr.isMortgaged());
        assertEquals(1600, alice.getCash());

        engine.unmortgage(rr);
        assertFalse(rr.isMortgaged());
        assertEquals(1490, alice.getCash());
    }

    @Test
    void cannotMortgageWithHousesInGroup() {
        GameEngine engine = newEngine(4L);
        Player alice = engine.getCurrentPlayer();
        List<Tile> browns = engine.getBoard().getGroup("Коричневая");
        browns.forEach(t -> {
            t.setOwner(alice);
            alice.addTile(t);
        });
        engine.setPhase(TurnPhase.END);
        engine.buildHouse(browns.get(0));

        assertThrows(InvalidMoveException.class, () -> engine.mortgage(browns.get(1)));
    }

    @Test
    void payJailFine() {
        GameEngine engine = newEngine(5L);
        Player alice = engine.getCurrentPlayer();
        alice.setPosition(Board.JAIL_POSITION);
        alice.setInJail(true);

        engine.payJailFine();
        assertFalse(alice.isInJail());
        assertEquals(1450, alice.getCash());
    }

    @Test
    void useJailCard() {
        GameEngine engine = newEngine(6L);
        Player alice = engine.getCurrentPlayer();
        alice.setPosition(Board.JAIL_POSITION);
        alice.setInJail(true);
        alice.addJailFreeCard();

        engine.useJailCard();
        assertFalse(alice.isInJail());
        assertEquals(0, alice.getJailFreeCards());
    }

    @Test
    void threeDoublesSendToJail() {
        long seed = findSeed(true, -1);
        GameEngine engine = newEngine(seed);
        Player alice = engine.getCurrentPlayer();
        alice.setDoublesCount(2);

        engine.roll();
        assertTrue(alice.isInJail());
        assertEquals(Board.JAIL_POSITION, alice.getPosition());
    }

    @Test
    void autoMortgageSavesFromBankruptcy() {
        long seed = findSeed(false, 3);
        GameEngine engine = newEngine(seed);
        Player alice = engine.getCurrentPlayer();
        Tile rr = engine.getBoard().getTile(5);
        rr.setOwner(alice);
        alice.addTile(rr);
        alice.subtractCash(1450);
        alice.setPosition(35);

        engine.roll();
        assertFalse(alice.isBankrupt());
        assertTrue(rr.isMortgaged());
        assertEquals(50, alice.getCash());
    }

    @Test
    void bankruptcyEndsGame() {
        long seed = findSeed(false, 3);
        GameEngine engine = newEngine(seed);
        Player alice = engine.getCurrentPlayer();
        alice.subtractCash(1450);
        alice.setPosition(35);

        engine.roll();
        assertTrue(alice.isBankrupt());
        assertTrue(engine.isGameOver());
        assertEquals("Борис", engine.getWinner().orElseThrow().getName());
    }

    @Test
    void maxTurnsEndsGameByNetWorth() {
        GameEngine engine = new GameEngine(42L, List.of("Алиса", "Борис"), 1);
        engine.getPlayers().get(1).addCash(500);
        engine.setPhase(TurnPhase.END);
        engine.endTurn();

        assertTrue(engine.isGameOver());
        assertEquals("Борис", engine.getWinner().orElseThrow().getName());
    }

    @Test
    void invalidPhaseThrowsException() {
        GameEngine engine = newEngine(1L);
        assertThrows(InvalidMoveException.class, engine::buy);
        engine.setPhase(TurnPhase.BUY);
        assertThrows(InvalidMoveException.class, engine::roll);
    }

    @Test
    void invalidActionsThrowException() {
        GameEngine engine = newEngine(1L);
        assertThrows(InvalidMoveException.class, engine::payJailFine);

        Tile zhitnaya = engine.getBoard().getTile(1);
        zhitnaya.setOwner(engine.getCurrentPlayer());
        engine.getCurrentPlayer().addTile(zhitnaya);
        engine.setPhase(TurnPhase.END);
        assertThrows(InvalidMoveException.class, () -> engine.buildHouse(zhitnaya));

        engine.setPhase(TurnPhase.GAME_OVER);
        assertThrows(InvalidMoveException.class, engine::endTurn);
    }

    @Test
    void engineNeverPrintsToConsole() {
        PrintStream oldOut = System.out;
        PrintStream oldErr = System.err;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out));
            System.setErr(new PrintStream(err));

            GameEngine engine = new GameEngine(42L, List.of("Алиса", "Борис", "Виктор"), 150);
            engine.runAutoGame();

            assertTrue(engine.isGameOver());
            assertEquals(0, out.size());
            assertEquals(0, err.size());
        } finally {
            System.setOut(oldOut);
            System.setErr(oldErr);
        }
    }

    @Test
    void sameSeedProducesIdenticalGame() {
        GameEngine e1 = new GameEngine(2026L, List.of("Алиса", "Борис"), 150);
        GameEngine e2 = new GameEngine(2026L, List.of("Алиса", "Борис"), 150);
        GameEngine e3 = new GameEngine(2027L, List.of("Алиса", "Борис"), 150);

        e1.runAutoGame();
        e2.runAutoGame();
        e3.runAutoGame();

        assertEquals(e1.getEvents(), e2.getEvents());
        assertEquals(e1.getWinner().map(Player::getName), e2.getWinner().map(Player::getName));
        assertNotEquals(e1.getEvents(), e3.getEvents());
    }

    private long findSeed(boolean needDoubles, int targetTotal) {
        for (long s = 1; s < 5000; s++) {
            Random r = new Random(s);
            new Deck<>(List.of(1, 2, 3, 4, 5, 6, 7, 8), r);
            new Deck<>(List.of(1, 2, 3, 4, 5, 6, 7, 8), r);
            int d1 = r.nextInt(6) + 1;
            int d2 = r.nextInt(6) + 1;
            if (needDoubles && d1 == d2) {
                return s;
            }
            if (!needDoubles && targetTotal > 0 && (d1 + d2) == targetTotal) {
                return s;
            }
        }
        throw new IllegalStateException();
    }
}
