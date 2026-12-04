# Монополия — Механика игры (2 этап)

Простая реализация механики «Монополии» на Java 17 (Maven, JUnit 5) на русском языке.

## Структура
- `com.monopoly.model` — `Board`, `Tile`, `TileType`, `Card`, `Deck<T>`, `Player`.
- `com.monopoly.engine` — `GameEngine`, `TurnPhase`, `InvalidMoveException`.
- `com.monopoly.app` — `ConsoleApp` (боты с `seed = 42` или игра человеком против бота).

## Запуск
- Тесты (21 сценарий JUnit 5): `mvn test` или вкладка **Testing** в VS Code.
- Консольная игра: `mvn exec:java` или кнопка **Run** в `ConsoleApp.java`.
