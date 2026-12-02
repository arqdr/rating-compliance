package ru.coursework.rating.domain;

public enum Descriptor {
    VIOLENCE("Насилие"),
    LANGUAGE("Грубая лексика"),
    FEAR("Пугающие сцены"),
    GAMBLING("Имитация азартных игр");

    private final String label;

    Descriptor(String label) { this.label = label; }

    public String label() { return label; }
}
