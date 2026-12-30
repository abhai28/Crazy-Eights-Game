package io.github.abhai28.crazyeights;

enum Direction {
    LEFT(1), RIGHT(-1);

    final int step;
    Direction(int step) { this.step = step; }
    Direction reverse() { return this == LEFT ? RIGHT : LEFT; }
}
