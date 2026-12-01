package com.fabri.ministerium;

public final class ReferenceId {
    private ReferenceId() {}
    public static String bible(String book, int chapter, int verse) {
        if (book == null || !book.matches("[A-Z0-9]{3}") || chapter < 1 || verse < 1)
            throw new IllegalArgumentException("Referencia bíblica inválida");
        return "bible:" + book + ":" + chapter + ":" + verse;
    }
    public static String catechism(int paragraph) {
        if (paragraph < 1 || paragraph > 2865) throw new IllegalArgumentException("Número del Catecismo inválido");
        return "ccc:" + paragraph;
    }
    public static String canon(int number) {
        if (number < 1 || number > 1752) throw new IllegalArgumentException("Canon inválido");
        return "cic:" + number;
    }
}
