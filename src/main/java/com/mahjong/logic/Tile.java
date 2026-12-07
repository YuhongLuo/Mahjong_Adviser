package com.mahjong.logic;

public enum Tile {
    // Characters (Wan / 万) - Index 0 to 8
    MAN_1("1m", Suit.CHARACTERS, 1), MAN_2("2m", Suit.CHARACTERS, 2), MAN_3("3m", Suit.CHARACTERS, 3),
    MAN_4("4m", Suit.CHARACTERS, 4), MAN_5("5m", Suit.CHARACTERS, 5), MAN_6("6m", Suit.CHARACTERS, 6),
    MAN_7("7m", Suit.CHARACTERS, 7), MAN_8("8m", Suit.CHARACTERS, 8), MAN_9("9m", Suit.CHARACTERS, 9),

    // Bamboo (Tiao / 条) - Index 9 to 17
    SOU_1("1s", Suit.BAMBOO, 1), SOU_2("2s", Suit.BAMBOO, 2), SOU_3("3s", Suit.BAMBOO, 3),
    SOU_4("4s", Suit.BAMBOO, 4), SOU_5("5s", Suit.BAMBOO, 5), SOU_6("6s", Suit.BAMBOO, 6),
    SOU_7("7s", Suit.BAMBOO, 7), SOU_8("8s", Suit.BAMBOO, 8), SOU_9("9s", Suit.BAMBOO, 9),

    // Dots (Bing / 筒) - Index 18 to 26
    PIN_1("1p", Suit.DOTS, 1), PIN_2("2p", Suit.DOTS, 2), PIN_3("3p", Suit.DOTS, 3),
    PIN_4("4p", Suit.DOTS, 4), PIN_5("5p", Suit.DOTS, 5), PIN_6("6p", Suit.DOTS, 6),
    PIN_7("7p", Suit.DOTS, 7), PIN_8("8p", Suit.DOTS, 8), PIN_9("9p", Suit.DOTS, 9),

    // Winds (Feng / 风) - Index 27 to 30
    EAST("E", Suit.HONOR, 1), SOUTH("S", Suit.HONOR, 2), WEST("W", Suit.HONOR, 3), NORTH("N", Suit.HONOR, 4),

    // Dragons (Jian / 箭) - Index 31 to 33
    RED("R", Suit.HONOR, 5), GREEN("G", Suit.HONOR, 6), WHITE("Wh", Suit.HONOR, 7),

    // Bonus / Flowers (Hua / 花) - Index 34 to 41 (1 copy each in deck)
    SPRING("F1", Suit.BONUS, 1), SUMMER("F2", Suit.BONUS, 2), AUTUMN("F3", Suit.BONUS, 3), WINTER("F4", Suit.BONUS, 4),
    PLUM("S1", Suit.BONUS, 5), ORCHID("S2", Suit.BONUS, 6), CHRYSANTHEMUM("S3", Suit.BONUS, 7), BAMBOO_FLOWER("S4", Suit.BONUS, 8);

    public enum Suit {
        CHARACTERS, BAMBOO, DOTS, HONOR, BONUS
    }

    private final String code;
    private final Suit suit;
    private final int value;

    Tile(String code, Suit suit, int value) {
        this.code = code;
        this.suit = suit;
        this.value = value;
    }

    public String getCode() { return code; }
    public Suit getSuit() { return suit; }
    public int getValue() { return value; }
    public boolean isNumberSuit() { return suit == Suit.CHARACTERS || suit == Suit.BAMBOO || suit == Suit.DOTS; }
    public boolean isBonus() { return suit == Suit.BONUS; }

    public static Tile fromCode(String code) {
        for (Tile t : values()) {
            if (t.code.equalsIgnoreCase(code.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown tile code: " + code);
    }
}

