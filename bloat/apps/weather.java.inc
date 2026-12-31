private static final String[] WHERE = {"НА КУХНЕ", "НА ДИВАНЕ", "В ХОЛОДИЛЬНИКЕ"};
private static final String[] WHEN = {"СЕГОДНЯ", "ЗАВТРА", "ПОСЛЕЗАВТРА"};
private static final int[] TEMP = {38, 21, 100, 25, 16, 29, 4, -18, 8};
private static final String[] WEATHER = {
    "Жарко. Солнечная сторона сковородки.",
    "Местами осадки из чайника. Наденьте тапки.",
    "Плотный туман. Пельмени готовы.",
    "Устойчивое тепло под одеялом.",
    "Холодный фронт. Кто-то забрал одеяло.",
    "К вечеру диван прогреет кот.",
    "Ясно. Через пустые полки видно лампочку.",
    "Арктический циклон с верхней полки.",
    "Кратковременная оттепель. Закройте дверцу!"
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % WHEN.length;
    else second = (second + 1) % WHERE.length;
}

private void render() {
    int day = second * 3 + first;
    show(WHERE[second] + "   /   " + WHEN[first], (TEMP[day] > 0 ? "+" : "") + TEMP[day] + " °C",
         WEATHER[day], first == 2 ? "Вернуться в сегодня" : "На день вперёд", "Сменить локацию");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(INK));
    c.drawCircle(69 + first * 80, 46, 32, fill(LEMON));
    for (int i = 0; i <= second; i++) {
        int x = 213 - i * 77;
        int y = 55 + i * 15;
        c.drawCircle(x, y, 22, fill(i == 1 ? LILAC : PAPER));
        c.drawRoundRect(x - 43, y - 5, x + 43, y + 22, 16, 16, brush);
    }
    if (first == 1) {
        for (int i = 0; i < 5; i++) c.drawCircle(182 + 15 * i, 87 + i % 2 * 11, 4, fill(ACCENT));
    }
}
