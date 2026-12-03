package com.monopoly.model;

public record Card(String text, CardType type, int value) {
    public enum CardType {
        GAIN_MONEY,
        PAY_MONEY,
        MOVE_TO,
        GO_TO_JAIL,
        JAIL_FREE
    }
}
