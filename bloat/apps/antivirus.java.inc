private static final String[] SPIKES = {"Кактус", "Ёж Семён", "Расчёска", "Ёлка"};
private static final String[] CLUES = {
    "Колючий, живёт на окне, любит горшки. Это ёж?",
    "Топает по лесу. На вопрос про яблоки закатывает глаза.",
    "Шестьдесят зубов. Встречается в ванной. Не кусается.",
    "Колючая, но в декабре надевает гирлянду."
};

private void act(boolean primary) {
    if (primary) first = 1 - first;
    else {
        second = (second + 1) % SPIKES.length;
        first = 0;
    }
}

private void render() {
    show("ИГРА  /  УГАДАЙ КОЛЮЧКУ " + (second + 1) + " ИЗ 4",
         first == 0 ? "Ёж или нет?" : SPIKES[second],
         first == 0 ? CLUES[second] : second == 1
              ? "Это точно ёж! Попросил не путать его с кактусом."
              : "Не ёж. Отпускаем под подписку о неколючести.",
         first == 0 ? "Узнать ответ" : "Спрятать ответ", "Следующая загадка");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(INK));
    for (int i = 0; i < 9; i++) {
        c.save();
        c.rotate(i * 22.5f - 90, 150, 69);
        c.drawRoundRect(146, 9 + (i + second) % 3 * 5, 154, 43, 4, 4, fill(ACCENT));
        c.restore();
    }
    c.drawOval(103, 27, 197, 98, fill(ACCENT));
    c.drawCircle(133, 59, 5, fill(INK));
    c.drawCircle(167, 59, 5, brush);
    c.drawOval(143, 69, 157, 79, brush);
    if (first == 1 && second == 1) c.drawCircle(191, 26, 13, fill(LEMON));
}
