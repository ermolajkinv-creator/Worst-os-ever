private static final String[] PATTERNS = {"Рябь", "Горошек", "Тоннель", "Тетрис на даче"};
private static final String[] PALETTE = {"ЯДОВИТАЯ", "КЛУБНИЧНАЯ", "СУМЕРЕЧНАЯ", "САЛАТОВАЯ"};
private static final int[] FOREGROUND = {LEMON, 0xffff325b, LILAC, 0xff81ffb0};
private static final int[] BACKGROUND = {INK, 0xffffc5d4, 0xff4664e4, 0xff3926ab};

private void act(boolean primary) {
    if (primary) first = (first + 1) % PATTERNS.length;
    else second = (second + 1) % PALETTE.length;
}

private void render() {
    show("ПАЛИТРА   /   " + PALETTE[second], PATTERNS[first],
         "Только предпросмотр. Рабочий стол отказался это носить.",
         "Другой узор", "Сменить палитру");
}

private void drawArt(Canvas c) {
    int fg = FOREGROUND[second], bg = BACKGROUND[second];
    c.drawRect(0, 0, 300, 112, fill(bg));
    if (first == 0) {
        c.rotate(-29, 150, 56);
        for (int i = -10; i <= 10; i++) {
            float x = 150 + i * 17;
            c.drawRect(x, -130, x + 7, 235, fill(fg));
        }
    } else if (first == 1) {
        for (int y = 0; y < 5; y++) for (int x = 0; x < 12; x++) {
            c.drawCircle(28 * x + 14 * (y % 2), 28 * y, 10, fill(fg));
        }
    } else if (first == 2) {
        for (int i = 13; i > 0; i--) {
            c.drawCircle(149, 56, i * 12, fill(i % 2 == 0 ? fg : bg));
        }
    } else {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 6; y++) {
            if ((x + y * y) % 3 == 0 || (x + y) % 5 == 1) {
                c.drawRect(19 * x, 19 * y, 19 * x + 19, 19 * y + 19, fill(fg));
            }
        }
    }
}
