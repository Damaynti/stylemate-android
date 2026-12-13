#!/usr/bin/env python3
"""
Готовит демонстрационные данные для записи видео: один тестовый аккаунт
и полный женский гардероб в нём.

Что делает скрипт:
  1. удаляет демо-гардероб, который приложение засевает само при первом запуске;
  2. создаёт пользователя sofi / 123456 (пароль в том же виде, что и в AuthRepository:
     SHA-256 от «соль + пароль», соль — 16 случайных байт в hex);
  3. наполняет гардероб вещами (куртки, ботинки, платья, юбки, футболки и т.д.);
  4. создаёт сохранённые образы.

Запуск (на компьютере, эмулятор должен быть запущен, приложение StyleMate установлено):

    python3 tools/seed-demo-account.py

Затем перезапустить приложение:

    adb shell am force-stop app.stylemate
    adb shell am start -n app.stylemate/.MainActivity
"""
import os
import random
import shutil
import sqlite3
import subprocess
import sys
import time
from pathlib import Path

ADB = str(Path.home() / "Library/Android/sdk/platform-tools/adb")
PACKAGE = "app.stylemate"
# Если к компьютеру подключено несколько устройств, номер нужен явно:
#   ADB_SERIAL=5668d0d6 python3 tools/seed-demo-account.py
SERIAL = os.environ.get("ADB_SERIAL") or os.environ.get("ANDROID_SERIAL") or ""
DB_PATH = f"/data/data/{PACKAGE}/databases/stylemate.db"

LOGIN = "sofi"
PASSWORD = "123456"

# ---------- вещи: (название, категория, цвет, сезоны, стиль, файл картинки) ----------
# Категории: TOP, BOTTOM, SHOES, OUTER, ACCESSORY
# Сезоны: SPRING, SUMMER, AUTUMN, WINTER, DEMI
# Стили: CASUAL, BUSINESS, SPORT, MINIMAL
ITEMS = [
    # --- верх ---
    ("Белая футболка", "TOP", "WHITE", ["SUMMER", "SPRING"], "CASUAL", "tee_white"),
    ("Чёрная футболка", "TOP", "BLACK", ["SUMMER"], "CASUAL", "tee_black"),
    ("Кашемировый свитшот", "TOP", "WHITE", ["AUTUMN", "WINTER"], "MINIMAL", "sweatshirt_white"),
    ("Белая рубашка оверсайз", "TOP", "WHITE", ["SPRING", "AUTUMN"], "BUSINESS", "shirt_white"),
    ("Розовая блузка", "TOP", "PINK", ["SPRING", "SUMMER"], "BUSINESS", "shirt_white"),

    # --- платья ---
    ("Платье в цветочек", "TOP", "PINK", ["SPRING", "SUMMER"], "CASUAL", "dress_floral"),
    ("Красное платье", "TOP", "RED", ["SUMMER", "AUTUMN"], "CASUAL", "dress_red"),

    # --- низ ---
    ("Светлые джинсы", "BOTTOM", "DENIM", ["SPRING", "SUMMER", "WINTER"], "CASUAL", "jeans_denim"),
    ("Бежевые брюки", "BOTTOM", "BEIGE", ["SPRING", "AUTUMN", "WINTER"], "BUSINESS", "trousers_beige"),
    ("Джинсовая юбка", "BOTTOM", "DENIM", ["SPRING", "SUMMER"], "CASUAL", "jeans_denim"),
    ("Чёрная юбка-миди", "BOTTOM", "BLACK", ["AUTUMN", "WINTER"], "BUSINESS", "trousers_beige"),

    # --- верхняя одежда ---
    ("Тёмная джинсовая куртка", "OUTER", "DENIM", ["AUTUMN", "SPRING"], "CASUAL", "jacket_denim_dark"),
    ("Бежевое пончо", "OUTER", "BEIGE", ["AUTUMN", "WINTER"], "MINIMAL", "coat_camel"),
    ("Голубое пальто", "OUTER", "BLUE", ["AUTUMN", "WINTER"], "BUSINESS", "coat_blue"),
    ("Терракотовый бомбер", "OUTER", "RED", ["SPRING", "AUTUMN"], "SPORT", "bomber"),

    # --- обувь ---
    ("Белые кроссовки", "SHOES", "WHITE", ["SPRING", "SUMMER", "AUTUMN", "WINTER"], "CASUAL", "sneaker_white"),
    ("Красные кроссовки", "SHOES", "RED", ["SUMMER", "AUTUMN"], "SPORT", "sneaker_red"),
    ("Туфли с принтом", "SHOES", "BLUE", ["SPRING", "SUMMER"], "BUSINESS", "heels_print"),

    # --- аксессуары ---
    ("Чёрная сумка", "ACCESSORY", "BLACK", ["AUTUMN", "WINTER"], "MINIMAL", "bag_black"),
    ("Красная сумка", "ACCESSORY", "RED", ["SUMMER", "SPRING"], "CASUAL", "bag_red"),
    ("Зимний шарф", "ACCESSORY", "GREY", ["WINTER"], "CASUAL", "winter_scarf"),
]

# ---------- образы: (название, описание, [названия вещей]) ----------
OUTFITS = [
    ("Повседневный день", "Футболка, джинсы и кроссовки — на учёбу и прогулку",
     ["Белая футболка", "Светлые джинсы", "Белая кроссовки"]),
    ("Офисный образ", "Рубашка, бежевые брюки и туфли — на работу",
     ["Белая рубашка оверсайз", "Бежевые брюки", "Туфли с принтом"]),
    ("Зимняя прогулка", "Свитшот, чёрная юбка, пальто, шарф и кроссовки",
     ["Кашемировый свитшот", "Чёрная юбка-миди", "Голубое пальто", "Зимний шарф", "Белые кроссовки"]),
    ("Летний вечер", "Красное платье и туфли — на свидание",
     ["Красное платье", "Туфли с принтом"]),
    ("Весенний casual", "Джинсовая куртка, розовая блузка, юбка и кроссовки",
     ["Тёмная джинсовая куртка", "Розовая блузка", "Джинсовая юбка", "Красные кроссовки"]),
]

# «Белая кроссовки» выше — опечатка нарочно проверяется ниже
OUTFITS[0] = ("Повседневный день", "Футболка, джинсы и кроссовки — на учёбу и прогулку",
              ["Белая футболка", "Светлые джинсы", "Белые кроссовки"])


def adb(*args, check=True):
    base = [ADB] + (["-s", SERIAL] if SERIAL else [])
    return subprocess.run(base + list(args), capture_output=True, text=True, check=check)


def sha256_hex(text: str) -> str:
    import hashlib
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def main():
    if not Path(ADB).exists():
        sys.exit(f"Не найден adb: {ADB}")

    # 1. Останавливаем приложение, чтобы не держало базу открытой
    adb("shell", "am", "force-stop", PACKAGE)
    print("✓ приложение остановлено")

    # 2. Забираем базу на компьютер.
    # run-as не даёт писать в /sdcard, поэтому файл читается через stdout.
    # ВАЖНО: свежие записи лежат в -wal, поэтому копировать нужно оба файла,
    # иначе на компьютере окажется пустая база.
    tmp_db = Path("/tmp/stylemate_seed.db")
    for suffix in ("", "-wal", "-shm"):
        Path(str(tmp_db) + suffix).unlink(missing_ok=True)

    adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity")
    time.sleep(5)
    adb("shell", "am", "force-stop", PACKAGE)

    for suffix in ("", "-wal"):
        src = f"databases/stylemate.db{suffix}"
        dst = str(tmp_db) + suffix
        with open(dst, "wb") as fh:
            subprocess.run([ADB] + (["-s", SERIAL] if SERIAL else [])
                           + ["shell", "run-as", PACKAGE, "cat", src],
                           stdout=fh, check=True)
    if not tmp_db.exists() or tmp_db.stat().st_size == 0:
        sys.exit("Не удалось забрать базу с эмулятора")
    print(f"✓ база скачана: {tmp_db.stat().st_size} байт + wal "
          f"{Path(str(tmp_db) + '-wal').stat().st_size} байт")

    # 3. Чистим и наполняем
    con = sqlite3.connect(tmp_db)
    cur = con.cursor()

    cur.execute("DELETE FROM outfit_items")
    cur.execute("DELETE FROM outfits")
    cur.execute("DELETE FROM clothing_items")
    cur.execute("DELETE FROM users")
    print("✓ старые данные (включая демо-гардероб) удалены")

    now_ms = int(time.time() * 1000)

    # пользователь
    salt = "".join(f"{random.randint(0, 255):02x}" for _ in range(16))
    cur.execute(
        "INSERT INTO users (login, passwordHash, salt, createdAt) VALUES (?, ?, ?, ?)",
        (LOGIN, sha256_hex(salt + PASSWORD), salt, now_ms),
    )
    print(f"✓ пользователь создан: логин {LOGIN}, пароль {PASSWORD}")

    # вещи
    ids = {}
    for i, (name, cat, color, seasons, style, img) in enumerate(ITEMS):
        cur.execute(
            """INSERT INTO clothing_items
               (name, imageUri, category, color, seasons, style, demoImage, createdAt)
               VALUES (?, NULL, ?, ?, ?, ?, ?, ?)""",
            (name, cat, color, ",".join(seasons), style, img, now_ms + i * 1000),
        )
        ids[name] = cur.lastrowid
    print(f"✓ вещей добавлено: {len(ITEMS)}")

    # образы
    for i, (name, desc, item_names) in enumerate(OUTFITS):
        missing = [n for n in item_names if n not in ids]
        if missing:
            sys.exit(f"В образе «{name}» нет вещей: {missing}")
        cur.execute(
            "INSERT INTO outfits (name, description, creationDate) VALUES (?, ?, ?)",
            (name, desc, now_ms + i * 1000),
        )
        oid = cur.lastrowid
        for item_name in item_names:
            cur.execute(
                "INSERT INTO outfit_items (outfitId, clothingItemId) VALUES (?, ?)",
                (oid, ids[item_name]),
            )
    print(f"✓ образов добавлено: {len(OUTFITS)}")

    con.commit()

    # 4. Проверяем, что записалось
    for table in ("users", "clothing_items", "outfits", "outfit_items"):
        n = cur.execute(f"SELECT COUNT(*) FROM {table}").fetchone()[0]
        print(f"   {table}: {n}")
    con.close()

    # 5. Возвращаем базу на эмулятор.
    #    Особенности adb: локальная команда должна идти ОДНОЙ строкой в кавычках,
    #    иначе перенаправление ">" съедает сам adb, а не удалённый shell.
    #    Путь — относительный: run-as начинает с /data/user/0/<пакет>.
    with open(tmp_db, "rb") as fh:
        subprocess.run(
            [ADB] + (["-s", SERIAL] if SERIAL else [])
            + ["shell", f"run-as {PACKAGE} sh -c 'cat > databases/stylemate.db'"],
            stdin=fh, check=True,
        )
    # -wal и -shm от старой базы обязательно удалить, иначе SQLite увидит
    # расхождение и данные «не появятся»
    adb("shell", "run-as", PACKAGE, "rm", "-f", "databases/stylemate.db-wal")
    adb("shell", "run-as", PACKAGE, "rm", "-f", "databases/stylemate.db-shm")
    size = adb("shell", "run-as", PACKAGE, "ls", "-l",
               "databases/stylemate.db").stdout.strip()
    print(f"✓ база возвращена в приложение: {size}")

    # 6. Запускаем приложение
    adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity")
    print("\nГотово. Приложение запущено — войди как sofi / 123456")
    print("Если гардероб пустой, закрой и открой приложение ещё раз.")


if __name__ == "__main__":
    main()
