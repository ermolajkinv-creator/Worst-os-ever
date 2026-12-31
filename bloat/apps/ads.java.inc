private static final String[] PRODUCT = {"Шампунь 5G", "Сапог Mini", "Пельмень Pro", "Кирпич SE", "Веник Max"};
private static final String[] SLOGAN = {
    "Смывает уведомления прямо с экрана.",
    "В два раза тяжелее. В три раза убедительнее.",
    "Умнее вашего холодильника. Но это не точно.",
    "Нужен каждому, кто уже купил всё ненужное.",
    "Эффект заметен сразу после возврата денег."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % SLOGAN.length;
    else second = (second + 1) % PRODUCT.length;
}

private void render() {
    show("СТУДИЯ РЕКЛАМЫ  /  ВАРИАНТ " + (second * 5 + first + 1), PRODUCT[second],
         SLOGAN[first], "Сочинить новый слоган", "Сменить товар");
}

private void drawArt(Canvas c) {
    c.drawRoundRect(0, 0, 300, 112, 16, 16, fill(INK));
    c.save();
    c.rotate(-8, 150, 56);
    for (int i = 0; i < 10; i++) {
        float h = 8 + ((i + first) * 13 + second * 3) % 29;
        c.drawRoundRect(21 + i * 27, 56 - h, 36 + i * 27, 56 + h, 8, 8,
                        fill((i + first) % 3 == 0 ? LEMON : ACCENT));
    }
    c.restore();
}
