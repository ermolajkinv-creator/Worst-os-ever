private static final String[] RELEASE = {
    "13.0", "12.9", "8.0", "4.4", "1.0", "0.1"
};
private static final String[] NOTES = {
    "Доступно обновление назад. Мы вернули старые ошибки по вашим просьбам.",
    "Убрали стабильность. Реклама теперь видна в два раза лучше.",
    "Исправили проблему, из-за которой всё работало.",
    "Снизили требования. Теперь хватит счётов и карандаша.",
    "Снова всё как в первый раз. Даже те же ошибки.",
    "Поздравляем! Осталось только изобрести телефон."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % RELEASE.length;
    else second = 1 - second;
}

private void render() {
    show("ХЛАМOS   /   " + (second == 0 ? "ИСТОРИЯ ВЕРСИЙ" : "СОСТАВ ПАКЕТА"),
         "Версия " + RELEASE[first],
         second == 0 ? NOTES[first] : (50 + first * 117) + " МБ шуток, " +
             (first + 1) * 13 + " новых ошибок и ровно 0 исправлений.",
         first == 5 ? "Вернуться в настоящее" : "Обновиться до " + RELEASE[first + 1],
         second == 0 ? "Что внутри?" : "К истории версий");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(INK));
    for (int i = 0; i < 6; i++) {
        c.save();
        int x = 16 + 46 * i;
        c.translate(x, 56);
        c.rotate(-45);
        int color = i == 5 - first ? LEMON : ACCENT;
        c.drawRect(0, 0, 37, 10, fill(color));
        c.drawRect(0, 0, 10, 37, brush);
        c.restore();
    }
}
