package com.monopoly.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class Deck<T> {
    private final Deque<T> cards;

    public Deck(List<T> items, Random random) {
        List<T> copy = new ArrayList<>(items);
        Collections.shuffle(copy, random);
        this.cards = new ArrayDeque<>(copy);
    }

    public T draw() {
        return cards.removeFirst();
    }

    public void putBack(T card) {
        cards.addLast(card);
    }

    public int size() {
        return cards.size();
    }
}
