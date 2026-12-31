private static final int[] CACHE = {42, 84, 168, 336, 672, 1344};
private static final String[] HINT = {
    "Найден мусор! Почти весь оставила сама Грязнуля.",
    "Кэш удалён. Сохранили копию и копию копии.",
    "Журнал очистки уже тяжелее самого мусора.",
    "Оптимизировали журнал. Написали об этом книгу.",
    "Сделали резервную копию книги. С картинками.",
    "Уборка окончена. Для новой уборки нужно больше места."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % CACHE.length;
    else first = first == 0 ? 5 : 0;
}

private void render() {
    show("МУСОР В КЭШЕ   /   ДУБЛЬ " + (first + 1), CACHE[first] + " МБ", HINT[first],
         first == 5 ? "Смять мусор в комок" : "Очистить кэш",
         first == 0 ? "Сразу заполнить всё" : "Отменить все уборки");
}

private void drawArt(Canvas c) {
    for (int i = 0; i < 48; i++) {
        int x = (i % 12) * 25 + 2;
        int y = 84 - i / 12 * 27;
        boolean full = (i * 13 + 9) % 48 < (first + 1) * 8;
        c.drawRoundRect(x, y, x + 21, y + 23, 4, 4, fill(full ? INK : 0x231b1232));
    }
}
