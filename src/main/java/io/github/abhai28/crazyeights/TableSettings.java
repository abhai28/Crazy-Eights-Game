package io.github.abhai28.crazyeights;

record TableSettings(int players, int bots, Difficulty difficulty) {
    enum Difficulty { EASY, MEDIUM, HARD }

    static final TableSettings DEFAULT = new TableSettings(4, 0, Difficulty.MEDIUM);

    TableSettings {
        if (players < 2 || players > 6 || bots < 0 || bots >= players || difficulty == null) {
            throw new IllegalArgumentException("Choose 2–6 seats with at least one human and a difficulty");
        }
    }

    int humans() {
        return players - bots;
    }

    boolean isBot(int seat) {
        return seat > humans();
    }
}
