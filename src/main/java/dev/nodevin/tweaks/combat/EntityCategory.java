package dev.nodevin.tweaks.combat;

public enum EntityCategory {
    HOSTILE("Враждебные мобы"),
    PEACEFUL("Мирные мобы"),
    NEUTRAL("Нейтральные мобы"),
    PLAYERS("Игроки"),
    OTHER("Прочие сущности");

    public final String title;

    EntityCategory(String title) {
        this.title = title;
    }
}
