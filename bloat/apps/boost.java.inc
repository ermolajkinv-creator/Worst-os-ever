private static final String[] SPEED = {
    "60 FPS", "30 FPS", "12 FPS", "3 FPS", "1 кадр/час", "1 кадр/мес."
};

private static final String[] HINT = {
    "Подозрительно плавно. MIUI 12 такое не одобрит.",
    "Половина кадров ушла на обед.",
    "Кино в два раза медленнее. Билеты вдвое дороже.",
    "Теперь можно рассмотреть каждую ошибку.",
    "Игра идёт. Вы успеете сходить в магазин.",
    "Готово! Следующий кадр придёт вместе с зарплатой."
};

private void act(boolean primary) {
    if (primary) first = (first + 1) % SPEED.length;
    else first = (first + SPEED.length - 1) % SPEED.length;
}

private void render() {
    show("ИГРОВОЙ РЕЖИМ   /   ЛАГ " + first + " ИЗ 5", SPEED[first], HINT[first],
         first == 5 ? "Вернуть все кадры" : "Усилить лаг",
         first == 0 ? "Сразу в слайд-шоу" : "Вернуть немного плавности");
}

private void drawArt(Canvas c) {
    for (int i = 0; i < 6; i++) {
        int x = i * 51;
        c.drawRoundRect(x, 83 - i * 16, x + 44, 108, 8, 8,
                        fill(i < 6 - first ? INK : 0x271b1232));
    }
}
