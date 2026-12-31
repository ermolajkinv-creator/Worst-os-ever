private static final String[] SUBJECT = {"Сенсация!", "Шок!", "Впервые!", "Эксклюзив!"};
private static final String[] TEASER = {
    "Парень выключил будильник. Что произошло спустя пять минут?",
    "Кот лёг на клавиатуру. Вы не поверите, что он написал!",
    "Инженеры придумали способ сделать батарею вечной!",
    "Открыт секрет, как прочитать эту новость на одной странице!"
};
private static final String[] PAYOFF = {
    "Будильник зазвонил снова.",
    "жжжжжжжжжжжжжжжжжжжжжжжжжжж",
    "Речь шла о чугунной батарее отопления.",
    "Нужно было дождаться четвёртой страницы."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % 4;
    else {
        second = (second + 1) % SUBJECT.length;
        first = 0;
    }
}

private void render() {
    String[] article = {TEASER[second], "Но сначала немного предыстории. Дело было во вторник.",
                        "Хотя нет, в среду. А теперь самое интересное…", PAYOFF[second]};
    show("ВЫДУМАННЫЕ НОВОСТИ  /  СТР. " + (first + 1) + " ИЗ 4",
         first == 3 ? "Вот и всё" : SUBJECT[second], article[first],
         first == 3 ? "Прочитать заново" : "Следующая страница",
         "Другой заголовок");
}

private void drawArt(Canvas c) {
    for (int i = 0; i < 4; i++) {
        int x = i * 76 + 1, y = first == i ? 2 : 15;
        c.drawRoundRect(x, y, x + 68, y + 94, 6, 6, fill(first == i ? INK : PAPER));
        c.drawRect(x + 8, y + 9, x + 60, y + 44, fill(first == i ? LEMON : LILAC));
        for (int line = 0; line < 4; line++) {
            int top = y + 52 + line * 9;
            c.drawRect(x + 8, top, x + (line == 3 ? 31 : 60), top + 5, fill(ACCENT));
        }
    }
}
