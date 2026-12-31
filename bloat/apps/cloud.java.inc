private static final String[] FILES = {"кот.jpg", "пятница.zip", "суп.mp3", "носки.pdf"};
private static final String[] RAIN = {
    "Пошёл мелкий дождь из шерсти. Кот остался сухим.",
    "Выпал понедельник. Кажется, архив испорчен.",
    "Местами фрикадельки. Ложки раскрываются автоматически.",
    "Выпал один носок. Второй остался в облаке."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % 3;
    else {
        second = (second + 1) % FILES.length;
        first = 0;
    }
}

private void render() {
    String[] report = {"Выберите выдуманный файл. Мы превратим его в осадки.",
                       "Файл испарился по расписанию. Туча готова к выдаче.", RAIN[second]};
    String[] action = {"Испарить файл", "Вызвать дождь", "Высушить тучу"};
    show("ОБЛАЧНЫЙ ПРОГНОЗ  /  " + (second + 1) + " ИЗ 4", FILES[second],
         report[first], action[first], "Другой файл");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(INK));
    c.drawCircle(146, 41, 31, fill(first == 0 ? PAPER : LILAC));
    c.drawCircle(185, 48, 21, brush);
    c.drawRoundRect(79, 35, 223, 71, 20, 20, brush);
    if (first == 2) {
        for (int i = 0; i < 9; i++) {
            int x = 90 + 15 * i, y = 81 + i % 2 * 13;
            c.drawRoundRect(x, y, x + 6, y + 10, 3, 3, fill(LEMON));
        }
    } else {
        c.drawCircle(131, 43, 4, fill(INK));
        c.drawCircle(163, 43, 4, brush);
        c.drawRoundRect(138, 55, 156, first == 0 ? 59 : 65, 5, 5, brush);
    }
}
