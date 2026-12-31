private void act(boolean primary) {
    if (!primary) {
        first = 0;
        second = (second + 1) % 7;
    } else if (first == 99) first = 100;
    else if (first == 0) first = 1;
    else first = 0;
}


private void render() {
    if (first > 0 && first < 99) first = Math.min(99, first + 7);
    int size = 4 << second;
    String hint, action;
    if (first == 0) {
        hint = "Выберите объём воображаемой памяти. Доставка прямо в воображение.";
        action = "Скачать " + size + " ГБ";
    } else if (first == 99) {
        hint = "Последний процент застрял в разъёме. Классика.";
        action = "Подуть в разъём";
    } else if (first == 100) {
        hint = "Память скачана! Телефон уже забыл, куда положил её.";
        action = "Забыть и начать заново";
    } else {
        hint = "Загружаем память по одному воспоминанию…";
        action = "Отменить загрузку";
        picture.postDelayed(redraw, 155);
    }
    show("ВООБРАЖАЕМАЯ ОЗУ  /  " + size + " ГБ", first == 0 ? size + " ГБ" : first + "%",
         hint, action, "Другой объём");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 16, 300, 88, 8, 8, fill(INK));
    for (int i = 0; i < 10; i++) {
        int x = 10 + i * 28;
        c.drawRoundRect(x, 26, x + 24, 76, 4, 4, fill((i + 1) * 10 <= first ? ACCENT : 0xff514570));
        c.drawRect(x + 4, 88, x + 20, 98, fill(INK));
    }
}
