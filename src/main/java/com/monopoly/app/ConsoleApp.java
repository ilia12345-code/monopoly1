package com.monopoly.app;

import com.monopoly.engine.GameEngine;
import com.monopoly.engine.TurnPhase;
import com.monopoly.model.Player;
import com.monopoly.model.Tile;

import java.util.List;
import java.util.Scanner;

public class ConsoleApp {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Монополия ===");
        System.out.println("1. Автоматическая партия ботов (зерно 42)");
        System.out.println("2. Играть против бота");
        System.out.print("Выберите режим [1-2]: ");

        String choice = scanner.hasNextLine() ? scanner.nextLine().trim() : "1";
        if ("2".equals(choice)) {
            playWithHuman(scanner);
        } else {
            runBots();
        }
    }

    private static void runBots() {
        GameEngine engine = new GameEngine(42L, List.of("Алиса", "Борис", "Виктор"), 150);
        engine.runAutoGame();
        engine.getEvents().forEach(System.out::println);
        printResults(engine);
    }

    private static void playWithHuman(Scanner scanner) {
        System.out.print("Введите ваше имя: ");
        String humanName = scanner.nextLine().trim();
        if (humanName.isEmpty()) {
            humanName = "Игрок";
        }

        GameEngine engine = new GameEngine(System.currentTimeMillis(), List.of(humanName, "Бот"), 150);
        int printedCount = 0;

        while (!engine.isGameOver()) {
            Player current = engine.getCurrentPlayer();
            boolean isHuman = current.getName().equals(humanName);

            if (engine.getPhase() == TurnPhase.ROLL) {
                if (current.isInJail()) {
                    if (isHuman && current.getCash() >= GameEngine.JAIL_FINE) {
                        System.out.print("Вы в тюрьме. Заплатить штраф $50? [д/н]: ");
                        if (scanner.nextLine().trim().toLowerCase().startsWith("д")) {
                            engine.payJailFine();
                        }
                    } else if (!isHuman && current.getCash() >= 200) {
                        engine.payJailFine();
                    }
                }
                engine.roll();
            }

            if (engine.getPhase() == TurnPhase.BUY) {
                Tile tile = engine.getPendingTile().orElseThrow();
                if (isHuman) {
                    System.out.printf("Купить «%s» за $%d? (ваш баланс $%d) [д/н]: ",
                            tile.getName(), tile.getPrice(), current.getCash());
                    String ans = scanner.nextLine().trim().toLowerCase();
                    if (ans.startsWith("д") || ans.startsWith("y")) {
                        engine.buy();
                    } else {
                        engine.decline();
                    }
                } else {
                    engine.buy();
                }
            }

            if (engine.getPhase() == TurnPhase.END) {
                engine.endTurn();
            }

            List<String> events = engine.getEvents();
            while (printedCount < events.size()) {
                System.out.println(events.get(printedCount++));
            }
        }
        printResults(engine);
    }

    private static void printResults(GameEngine engine) {
        System.out.println("\n=== Итоги игры ===");
        for (Player p : engine.getRanking()) {
            System.out.printf("%s: наличные $%d, капитал $%d%s%n",
                    p.getName(), p.getCash(), p.getNetWorth(), p.isBankrupt() ? " [БАНКРОТ]" : "");
        }
    }
}
