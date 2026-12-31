private static final String[] GOODS = {
    "Воздух Pro", "Пиксель б/у", "Невидимый чехол", "Оптовый лаг", "Подписка на ВКЛ"
};
private static final String[] DETAILS = {
    "Новая партия из пустых коробок. Без запаха успеха.",
    "Почти не бит. Бывший владелец смотрел только в угол.",
    "Бесплатная доставка. Возможно, он уже здесь.",
    "Семейная упаковка. Хватит на три поколения.",
    "Теперь телефон можно включать до двух раз в месяц."
};

private void act(boolean primary) {
    if (primary) second = (second + 1) % 4;
    else first = (first + 1) % GOODS.length;
}

private void render() {
    show("ВСЁ ПО 0 ₽    /    В КОРЗИНЕ " + second + " ИЗ 3", GOODS[first],
         second == 3 ? "Корзина переполнена! Заказывать всё равно нечего." : DETAILS[first],
         second == 3 ? "Вытряхнуть корзину" : "В корзину за 0 ₽", "Следующий товар");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(PAPER));
    for (int i = 0; i < 35; i++) {
        int x = 15 + i * 5;
        int w = 1 + (i * i + first + i / 3) % 4;
        c.drawRect(x, 16, x + w, i % 5 == 0 ? 96 : 86, fill(INK));
    }
    c.save();
    c.rotate(-9, 242, 56);
    c.drawCircle(242, 56, 46, fill(INK));
    brush.setTextSize(34);
    brush.setTypeface(Typeface.DEFAULT_BOLD);
    brush.setTextAlign(Paint.Align.CENTER);
    c.drawText("0 ₽", 242, 67, fill(LEMON));
    c.restore();
}
