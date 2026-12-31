private static final String[] TERMS = {
    "Игрушечный аккумулятор заряжен. Займём ещё немного у завтрашнего дня?",
    "Ура! Теперь в завтрашнем дне на одну пятую меньше утра.",
    "В счёт процентов списан завтрак. Кофе остался.",
    "Кофе тоже ушёл. Пробуждение перенесли на обед.",
    "В залоге весь вторник. Пора вернуть долг."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % TERMS.length;
    else first = first == 0 ? 4 : first - 1;
}

private void render() {
    show("ИГРУШЕЧНЫЙ ЗАРЯД  /  В ДОЛГ " + (20 * first) + "%",
         (100 + 20 * first) + "%", TERMS[first],
         first < 4 ? "Занять ещё 20%" : "Погасить весь долг",
         first == 0 ? "Заложить вторник" : "Вернуть 20%");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(4, 12, 286, 100, 14, 14, fill(INK));
    c.drawRoundRect(281, 37, 298, 75, 4, 4, brush);
    for (int i = 0; i < 9; i++) {
        int x = 12 + i * 30;
        c.drawRoundRect(x, 21, x + 26, 91, 6, 6,
                fill(i < 5 ? ACCENT : i < 5 + first ? LILAC : 0xff483a66));
    }
}
