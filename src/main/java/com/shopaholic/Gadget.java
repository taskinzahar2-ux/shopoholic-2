package com.shopaholic;

/** 15 бытовых приборов с функциями. */
public enum Gadget {
    AIR_CONDITIONER("air_conditioner", "Кондиционер", "Air Conditioner", 10, 150, "Тушит огонь и даёт огнестойкость на 60 секунд."),
    SPEAKER("speaker", "Колонка", "Speaker", 20, 120, "Басовая волна отталкивает всех вокруг."),
    VACUUM("vacuum", "Пылесос", "Vacuum Cleaner", 30, 100, "Втягивает все предметы вокруг к тебе."),
    MICROWAVE("microwave", "Микроволновка", "Microwave", 20, 140, "Готовит сырую еду из другой руки."),
    HAIRDRYER("hairdryer", "Фен", "Hair Dryer", 15, 80, "Поток воздуха: медленное падение на 30 секунд."),
    FAN("fan", "Вентилятор", "Fan", 25, 90, "Подбрасывает тебя вверх."),
    IRON("iron", "Утюг", "Iron", 20, 110, "Чинит предмет из другой руки."),
    FRIDGE("mini_fridge", "Мини-холодильник", "Mini Fridge", 8, 130, "Восполняет голод."),
    COFFEE("coffee_machine", "Кофемашина", "Coffee Machine", 12, 160, "Регенерация и немного еды."),
    LAMP("lamp", "Настольная лампа", "Desk Lamp", 10, 70, "Ночное зрение на 5 минут."),
    HUMIDIFIER("humidifier", "Увлажнитель", "Humidifier", 10, 90, "Дыхание под водой на 3 минуты."),
    TV("tv", "Телевизор", "TV", 10, 200, "Подсвечивает всех существ вокруг на 30 секунд."),
    CONSOLE("console", "Игровая приставка", "Game Console", 6, 250, "Удача на 5 минут."),
    DRONE("drone", "Дрон", "Drone", 15, 220, "Мощный рывок вперёд."),
    WASHER("washing_machine", "Стиралка", "Washing Machine", 6, 180, "Снимает все эффекты и даёт поглощение.");

    public final String id;
    public final String ruName;
    public final String enName;
    public final int durability;
    public final int price;
    public final String description;

    Gadget(String id, String ruName, String enName, int durability, int price, String description) {
        this.id = id;
        this.ruName = ruName;
        this.enName = enName;
        this.durability = durability;
        this.price = price;
        this.description = description;
    }
}
