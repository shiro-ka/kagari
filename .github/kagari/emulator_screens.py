import os
import re
import subprocess
import time

import emulator_login as e

PACKAGE = "lab49.kagari"
ACTIVITY = "dev.dimension.flare.MainActivity"


def back(times=1):
    for _ in range(times):
        e.adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)


def reset_home():
    back(4)
    e.adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/{ACTIVITY}")
    time.sleep(6)


def record(name):
    e.shot(name)
    e.dump(name)


def open_drawer():
    if not e.tap("ナビゲーションメニューを開く", timeout=10):
        return False
    time.sleep(2)
    if e.find("自分", timeout=3, exact=True) is None:
        e.tap(e.HANDLE.lstrip("@"), timeout=5)
        time.sleep(2)
    record("drawer")
    return True


def notifications():
    if not e.tap("通知", timeout=10, exact=True):
        return
    time.sleep(6)
    record("notifications")
    if e.tap("メンション", timeout=5):
        time.sleep(6)
        record("notifications-mentions")


def profile_tabs():
    if not open_drawer():
        return
    if not e.tap("自分", timeout=5, exact=True):
        return
    time.sleep(8)
    record("profile")
    for label, name in (
        ("動画", "profile-videos"),
        ("フィード", "profile-feeds"),
        ("スターターパック", "profile-starter-packs"),
        ("リスト", "profile-lists"),
        ("Mado", "profile-mado"),
    ):
        node = e.find(label, last=True, timeout=4, exact=True)
        if node is None:
            e.adb("shell", "input", "swipe", "900", "1000", "200", "1000", "300")
            time.sleep(1)
            node = e.find(label, last=True, timeout=4, exact=True)
        if node is None:
            write_note(name, f"{label} が見つからない")
            continue
        x, y = e.center(node)
        e.adb("shell", "input", "tap", str(x), str(y))
        time.sleep(6)
        record(name)
    if e.tap("プロフィールを編集", timeout=5, exact=True):
        time.sleep(6)
        record("profile-edit")
        back()
        time.sleep(2)
        record("profile-edit-closed")


def account_menu(item, name):
    if not open_drawer():
        return False
    if not e.tap("設定", timeout=5, exact=True):
        return False
    time.sleep(3)
    if not e.tap("アカウント", timeout=5, exact=True):
        return False
    time.sleep(3)
    record(f"{name}-accounts")
    if not e.tap("さらに表示", timeout=5, exact=True):
        return False
    time.sleep(2)
    record(f"{name}-menu")
    if not e.tap("モデレーション", timeout=5, exact=True):
        return False
    time.sleep(6)
    record(f"{name}-moderation")
    if item is None:
        return True
    if not e.tap(item, timeout=5, exact=True):
        return False
    time.sleep(6)
    record(name)
    return True


def muted_words():
    if not account_menu("ミュートワード", "muted-words"):
        return
    word = "kagaritest"
    root = e.dump()
    fields = [n for n in root.iter("node") if n.get("class") == "android.widget.EditText"] if root is not None else []
    if not fields:
        return
    x, y = e.center(fields[0])
    e.adb("shell", "input", "tap", str(x), str(y))
    time.sleep(1)
    e.type_text(word, 0.2)
    time.sleep(1)
    e.hide_ime()
    record("muted-words-typed")
    if word in e.field_texts():
        if e.tap("追加", timeout=5, exact=True):
            time.sleep(6)
            record("muted-words-added")
            node = e.find(word, timeout=5, exact=True)
            if node is not None:
                root = e.dump()
                _, y = e.center(node)
                buttons = [
                    n for n in root.iter("node")
                    if n.get("clickable") == "true" and abs(e.center(n)[1] - y) < 80 and e.center(n)[0] > 800
                ]
                if buttons:
                    x, y = e.center(buttons[-1])
                    e.adb("shell", "input", "tap", str(x), str(y))
                    time.sleep(6)
                    record("muted-words-removed")


def shown_texts():
    root = e.dump()
    return [n.get("text") or "" for n in root.iter("node")] if root is not None else []


def words_on_screen():
    skip = {"https", "http"}
    found = []
    for text in shown_texts():
        if text.startswith("@") or len(text) < 12:
            continue
        found += re.findall(r"(?<!\S)([A-Za-z]{4,})(?=[!?.,]*(?:\s|$))", re.sub(r"https?://\S+", " ", text))
    words = dict.fromkeys(w.lower() for w in found)
    return sorted((w for w in words if w not in skip), key=len, reverse=True)


def edit_muted_word(word, add):
    reset_home()
    if not account_menu("ミュートワード", "mute-offline"):
        return False
    if add:
        for attempt in range(4):
            root = e.dump()
            fields = [n for n in root.iter("node") if n.get("class") == "android.widget.EditText"] if root is not None else []
            if not fields:
                time.sleep(2)
                continue
            x, y = e.center(fields[0])
            e.adb("shell", "input", "tap", str(x), str(y))
            time.sleep(2)
            e.clear_field()
            if attempt % 2 == 0:
                e.type_text(word, 0.4)
            else:
                e.adb("shell", "input", "text", word)
            time.sleep(2)
            texts = e.field_texts()
            record(f"mute-offline-typed-{attempt}")
            write_note("mute-offline", f"入力 {attempt}: {texts}")
            if word in texts:
                break
        else:
            return False
        if not e.tap("追加", timeout=5, exact=True):
            return False
        time.sleep(6)
        record("mute-offline-added")
        return word not in e.field_texts() and e.find(word, timeout=5, exact=True) is not None
    node = e.find(word, timeout=5, exact=True)
    if node is None:
        return False
    _, y = e.center(node)
    buttons = [n for n in e.dump().iter("node") if n.get("clickable") == "true" and abs(e.center(n)[1] - y) < 80 and e.center(n)[0] > 800]
    x, y = e.center(buttons[-1])
    e.adb("shell", "input", "tap", str(x), str(y))
    time.sleep(6)
    return True


def muted_word_offline():
    for package in ("com.google.android.inputmethod.latin", "com.android.inputmethod.latin"):
        e.adb("shell", "pm", "disable-user", "--user", "0", package)
    time.sleep(3)
    ime = e.adb("shell", "settings", "get", "secure", "default_input_method", capture=True).decode("utf-8", "replace").strip()
    write_note("mute-offline", f"キーボード: {ime}")
    words = []
    for _ in range(12):
        words = words_on_screen()
        if words:
            break
        e.adb("shell", "input", "swipe", "540", "1700", "540", "800", "400")
        time.sleep(2)
    record("mute-offline-start")
    if not words:
        write_note("mute-offline", "英字の語が無い")
        return
    for word in words[:4]:
        if mute_and_go_offline(word):
            return


def mute_and_go_offline(word):
    seen = lambda: [t[:50] for t in shown_texts() if word in t.lower()]
    write_note("mute-offline", f"語: {word}")
    try:
        added = edit_muted_word(word, True)
        write_note("mute-offline", f"足した: {added}")
        if not added:
            return False
        reset_home()
        time.sleep(6)
        hidden = True
        for page in range(4):
            found = seen()
            hidden = hidden and not found
            write_note("mute-offline", f"足したあとのホーム {page}: 文字 {len(shown_texts())} 個 / 見えた {found}")
            e.adb("shell", "input", "swipe", "540", "1700", "540", "900", "400")
            time.sleep(2)
        record("mute-offline-muted")
        if not hidden:
            return False
        e.adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
        time.sleep(3)
        e.adb("shell", "am", "force-stop", PACKAGE)
        time.sleep(2)
        e.adb("shell", "am", "start", "-n", f"{PACKAGE}/{ACTIVITY}")
        for i in range(10):
            texts = shown_texts()
            if i >= 4:
                e.adb("shell", "input", "swipe", "540", "1700", "540", "900", "400")
            write_note("mute-offline", f"通信なし {i}: 文字 {len(texts)} 個 / 見えた {[t[:50] for t in texts if word in t.lower()]}")
            if i in (1, 4, 9):
                record(f"mute-offline-{i}")
            time.sleep(1)
        return True
    finally:
        e.adb("shell", "cmd", "connectivity", "airplane-mode", "disable")
        time.sleep(15)
        write_note("mute-offline", f"消した: {edit_muted_word(word, False)}")
        record("mute-offline-removed")


def moderation():
    if not account_menu(None, "moderation"):
        return
    e.adb("shell", "input", "swipe", "540", "1800", "540", "600", "400")
    time.sleep(2)
    record("moderation-scrolled")


def moderation_lists():
    if account_menu("ミュートしたアカウント", "muted-accounts"):
        reset_home()
    if account_menu("ブロックしたアカウント", "blocked-accounts"):
        pass


def direct_messages():
    if not open_drawer():
        return
    if not e.tap("メッセージ", timeout=5, exact=True):
        return
    time.sleep(8)
    record("dm-list")
    root = e.dump()
    if root is None:
        return
    rows = [
        n for n in root.iter("node")
        if n.get("clickable") == "true" and 400 < e.center(n)[1] < 2000 and e.center(n)[0] > 300
    ]
    if not rows:
        return
    x, y = e.center(rows[0])
    e.adb("shell", "input", "tap", str(x), str(y))
    time.sleep(8)
    record("dm-conversation")


def compose_full_screen():
    if not e.tap("投稿の作成", timeout=10):
        return
    time.sleep(4)
    record("compose-dialog")
    e.tap("戻る", timeout=5, exact=True)
    time.sleep(2)
    if not open_drawer():
        return
    if not e.tap("設定", timeout=5, exact=True):
        return
    time.sleep(3)
    if not e.tap("画面の作り", timeout=5, exact=True):
        return
    time.sleep(3)
    record("settings-frame")
    if not e.tap("投稿画面を全画面で開く", timeout=5, exact=True):
        return
    time.sleep(2)
    record("settings-frame-on")
    reset_home()
    if not e.tap("投稿の作成", timeout=10):
        return
    time.sleep(4)
    record("compose-full-screen")
    e.tap("戻る", timeout=5, exact=True)
    time.sleep(2)


def long_press(label):
    node = e.find(label, last=True, timeout=10, exact=True)
    if node is None:
        return False
    x, y = e.center(node)
    e.adb("shell", "input", "swipe", str(x), str(y), str(x), str(y), "900")
    time.sleep(2)
    return True


def decks():
    record("deck-one")
    if not e.tap("タブを編集", timeout=10):
        return
    time.sleep(4)
    record("deck-tab-settings")
    if not e.tap("今の列を新しいデッキとして保存", timeout=5):
        return
    time.sleep(2)
    record("deck-add-field")
    if not e.tap("保存", timeout=5, exact=True):
        return
    time.sleep(3)
    record("deck-tab-settings-two")
    back()
    time.sleep(3)
    record("deck-two")
    if not e.tap("デッキ", last=True, timeout=10, exact=True):
        return
    time.sleep(3)
    record("deck-sheet")
    if not e.tap("デッキ 1", timeout=5, exact=True):
        return
    time.sleep(4)
    record("deck-switched")
    if e.tap("通知", timeout=10, exact=True):
        time.sleep(4)
        if long_press("デッキ"):
            time.sleep(3)
            record("deck-long-press-from-notifications")
    if long_press("ホーム"):
        time.sleep(3)
        record("home-long-press")


def deck_labels():
    root = e.dump()
    if root is None:
        return []
    return [n.get("text") for n in root.iter("node") if (n.get("text") or "").startswith("デッキ ")]


def add_deck():
    if not e.tap("今の列を新しいデッキとして保存", timeout=5):
        return False
    time.sleep(2)
    if not e.tap("保存", timeout=5, exact=True):
        return False
    time.sleep(3)
    return True


def tap_in_row(label, button):
    row = e.find(label, timeout=5, exact=True)
    root = e.dump()
    if row is None or root is None:
        return False
    _, y = e.center(row)
    buttons = [n for n in root.iter("node") if button in (n.get("content-desc"), n.get("text"))]
    if not buttons:
        return False
    x, y = e.center(min(buttons, key=lambda n: abs(e.center(n)[1] - y)))
    e.adb("shell", "input", "tap", str(x), str(y))
    time.sleep(2)
    return True


def deck_names():
    if not e.tap("タブを編集", timeout=10):
        return
    time.sleep(4)
    while len(deck_labels()) < 2:
        if not add_deck():
            return
    back()
    time.sleep(3)
    if not e.tap("デッキ", last=True, timeout=10, exact=True):
        return
    time.sleep(3)
    if not add_deck():
        return
    record("deck-names-three")
    write_note("deck-names", f"three: {deck_labels()}")
    if not tap_in_row("デッキ 2", "削除") or not e.tap("削除する?", timeout=5, exact=True):
        write_note("deck-names", "could not delete")
        return
    time.sleep(3)
    record("deck-names-deleted")
    write_note("deck-names", f"deleted: {deck_labels()}")
    if not add_deck():
        return
    record("deck-names-added-again")
    write_note("deck-names", f"added again: {deck_labels()}")


def scroll_down(times=3):
    for _ in range(times):
        e.adb("shell", "input", "swipe", "540", "1700", "540", "700", "300")
        time.sleep(1)
    e.adb("shell", "input", "swipe", "540", "900", "540", "1500", "150")
    time.sleep(2)


def deck_positions():
    if not e.tap("タブを編集", timeout=10):
        return
    time.sleep(4)
    row = e.find("フォロー中", last=True, timeout=5, exact=True)
    if row is None:
        return
    _, y = e.center(row)
    e.adb("shell", "input", "swipe", "700", str(y), "40", str(y), "300")
    time.sleep(3)
    record("deck-position-removed")
    back()
    time.sleep(3)
    if not long_press("デッキ"):
        return
    time.sleep(4)
    if not e.tap("フォロー中", timeout=10, exact=True):
        return
    time.sleep(6)
    scroll_down()
    time.sleep(3)
    record("deck-position-scrolled")
    if not long_press("デッキ"):
        return
    time.sleep(4)
    record("deck-position-other")
    if not long_press("デッキ"):
        return
    time.sleep(4)
    if not e.tap("フォロー中", timeout=10, exact=True):
        return
    time.sleep(4)
    record("deck-position-back")


def frame_settings():
    if not open_drawer():
        return False
    if not e.tap("設定", timeout=5, exact=True):
        return False
    time.sleep(3)
    if not e.tap("画面の作り", timeout=5, exact=True):
        return False
    time.sleep(3)
    return True


def bar_style(label):
    if not e.tap("下部バーのスタイル", timeout=5, exact=True):
        return False
    time.sleep(2)
    if not e.tap(label, last=True, timeout=5, exact=True):
        return False
    time.sleep(2)
    return True


def deck_bar_styles():
    for steps, name in (
        (["フローティング(コンパクト)"], "deck-bar-compact"),
        (["クラシック"], "deck-bar-classic"),
        (["labels"], "deck-bar-classic-labels"),
        (["フローティング"], "deck-bar-floating-labels"),
    ):
        if not frame_settings():
            return
        for step in steps:
            if step == "labels":
                if not e.tap("下部バーのテキストを表示", timeout=5, exact=True):
                    return
                time.sleep(2)
            elif not bar_style(step):
                return
        record(f"{name}-settings")
        reset_home()
        record(name)


def newest_at_bottom():
    if not open_drawer() or not e.tap("設定", timeout=5, exact=True):
        return
    time.sleep(3)
    if not e.tap("タイムライン", timeout=5, exact=True):
        return
    time.sleep(3)
    for _ in range(4):
        if e.find("新しい投稿を下に並べる", timeout=2, exact=True) is not None:
            break
        e.adb("shell", "input", "swipe", "540", "1700", "540", "1000", "300")
        time.sleep(1)
    if not e.tap("新しい投稿を下に並べる", timeout=3, exact=True):
        write_note("newest-at-bottom", "設定が見つからない")
        return
    time.sleep(2)
    record("newest-at-bottom-settings")
    reset_home()
    for tab, tab_name in (("フォロー中", "following"), ("みつけよう", "discover")):
        if e.tap(tab, timeout=10, exact=True):
            newest_at_bottom_tab(f"newest-at-bottom-{tab_name}")


def newest_at_bottom_tab(prefix):
    time.sleep(6)
    for _ in range(6):
        e.adb("shell", "input", "swipe", "540", "1700", "540", "500", "200")
        time.sleep(1)
    time.sleep(3)
    record(f"{prefix}-before")
    for place in ("edge", "scrolled"):
        if place == "scrolled":
            e.adb("shell", "input", "swipe", "540", "900", "540", "1300", "600")
            time.sleep(3)
        for target in ("post", "profile"):
            open_and_return(f"{prefix}-{place}-{target}", target)


def timeline_marks(suffixes=("分前", "時間前", "日前", "昨日", "月", "日")):
    root = e.dump()
    if root is None:
        return []
    return [n for n in root.iter("node") if (n.get("text") or "").endswith(suffixes) and 350 < e.center(n)[1] < 1900]


def element_positions():
    root = e.dump()
    if root is None:
        return []
    found = []
    for n in root.iter("node"):
        text = n.get("text") or n.get("content-desc") or ""
        if not text or text.endswith("前") or text in ("ホーム", "通知", "見つける", "投稿の作成", "デッキ"):
            continue
        top = int(re.findall(r"\d+", n.get("bounds") or "0")[1])
        if 300 < top < 2200:
            found.append((re.sub(r"\d+", "0", text[:16]), top))
    return found


def open_and_return(name, target):
    marks = timeline_marks()
    if not marks:
        write_note("newest-at-bottom", f"{name}: 押す投稿が見つからない")
        return
    x, y = e.center(marks[-1])
    record(f"{name}-before")
    before = element_positions()
    e.adb("shell", "input", "tap", str(x if target == "post" else 90), str(y if target == "post" else y + 35))
    time.sleep(5)
    record(f"{name}-opened")
    opened = screen_has("投稿") if target == "post" else e.find("フォロワー", timeout=3) is not None
    back()
    time.sleep(4)
    record(f"{name}-after")
    after = element_positions()
    if not opened or not before:
        result = "比べられない"
    elif before == after:
        result = "同じ"
    else:
        moved = [(old, new) for old, new in zip(before, after) if old != new]
        result = f"ずれた {moved[:4]}"
    write_note("newest-at-bottom", f"{name}: {result}(開いた={opened} 要素={len(before)}と{len(after)})")


def screen_has(label):
    return e.find(label, timeout=3, exact=True) is not None


def write_note(name, text):
    with open(f"{e.OUT}/{name}.txt", "a") as f:
        f.write(text + "\n")
    print(f"{name}: {text}", flush=True)


def edge_back(distance=700, duration=300):
    e.adb("shell", "input", "swipe", "1075", "1200", str(1075 - distance), "1200", str(duration))
    time.sleep(3)


def open_draft_box_from_compose(name):
    if not e.tap("投稿の作成", timeout=10):
        return False
    time.sleep(4)
    if not e.tap("下書き", timeout=5, exact=True):
        record(f"{name}-no-draft-button")
        return False
    time.sleep(3)
    record(f"{name}-list")
    return True


def hard_reset():
    e.adb("shell", "am", "force-stop", PACKAGE)
    e.adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/{ACTIVITY}")
    time.sleep(8)


def enable_ime():
    out = e.adb("shell", "ime", "list", "-a", "-s", capture=True).decode("utf-8", "replace")
    for ime in out.split():
        e.adb("shell", "ime", "enable", ime)
    if out.split():
        e.adb("shell", "ime", "set", out.split()[0])


def toggle_compose_full_screen():
    if not open_drawer():
        return False
    if not e.tap("設定", timeout=5, exact=True):
        return False
    time.sleep(3)
    if not e.tap("画面の作り", timeout=5, exact=True):
        return False
    time.sleep(3)
    if not e.tap("投稿画面を全画面で開く", timeout=5, exact=True):
        return False
    time.sleep(2)
    return True


def draft_state():
    return f"compose={screen_has('投稿を送信')} list={screen_has('draftback')} ask={screen_has('下書きを保存しますか？')}"


def draft_back_round(prefix):
    for kind in ("key", "edge", "edge-short", "arrow"):
        hard_reset()
        if not open_draft_box_from_compose(f"{prefix}-{kind}"):
            continue
        if kind == "key":
            back()
        elif kind == "edge":
            edge_back()
        elif kind == "edge-short":
            edge_back(150, 2500)
        else:
            e.tap("戻る", timeout=5, exact=True)
            time.sleep(3)
        record(f"{prefix}-{kind}-after")
        write_note("draft-back", f"{prefix} {kind}: {draft_state()}")
        if kind == "edge":
            edge_back()
            record(f"{prefix}-{kind}-after-2")
            write_note("draft-back", f"{prefix} {kind} 2: {draft_state()}")
    hard_reset()
    if open_draft_box_from_compose(f"{prefix}-open"):
        e.tap("draftback", timeout=5)
        time.sleep(4)
        record(f"{prefix}-open-compose")
        write_note("draft-back", f"{prefix} open: text={'draftback' in ''.join(e.field_texts())}")
        e.hide_ime()
        edge_back()
        record(f"{prefix}-open-after-back")
        write_note("draft-back", f"{prefix} open-back: {draft_state()}")
        edge_back()
        record(f"{prefix}-open-after-back-2")
        write_note("draft-back", f"{prefix} open-back 2: {draft_state()}")
    hard_reset()
    if open_draft_box_from_compose(f"{prefix}-edit"):
        e.tap("draftback", timeout=5)
        time.sleep(4)
        e.type_text("x", 0.1)
        time.sleep(1)
        e.hide_ime()
        edge_back()
        record(f"{prefix}-edit-after-back")
        write_note("draft-back", f"{prefix} edit-back: {draft_state()}")
        e.tap("キャンセル", timeout=5, exact=True)
        time.sleep(3)


def draft_box_back():
    e.adb("shell", "cmd", "overlay", "enable", "com.android.internal.systemui.navbar.gestural")
    enable_ime()
    time.sleep(3)
    if not e.tap("投稿の作成", timeout=10):
        return
    time.sleep(4)
    e.type_text("draftback", 0.1)
    time.sleep(1)
    e.tap("戻る", timeout=5, exact=True)
    time.sleep(2)
    write_note("draft-back", f"new-post close: {draft_state()}")
    e.tap("保存", timeout=5, exact=True)
    time.sleep(3)
    recorder = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "180", "/sdcard/draft-back.mp4"])
    time.sleep(1)
    try:
        draft_back_round("draft")
    finally:
        time.sleep(2)
        e.adb("shell", "pkill", "-INT", "screenrecord")
        time.sleep(4)
        recorder.terminate()
        e.adb("pull", "/sdcard/draft-back.mp4", f"{e.OUT}/draft-back.mp4")
    hard_reset()
    if toggle_compose_full_screen():
        try:
            draft_back_round("draft-full")
        finally:
            hard_reset()
            toggle_compose_full_screen()
    e.disable_ime()
    hard_reset()


def main():
    os.makedirs(e.OUT, exist_ok=True)
    e.adb("shell", "cmd", "locale", "set-app-locales", PACKAGE, "--locales", "ja-JP")
    e.adb("shell", "am", "force-stop", PACKAGE)
    e.disable_ime()
    reset_home()
    for step in (muted_word_offline,):
        try:
            step()
        except Exception as error:
            e.shot(f"{step.__name__}-error")
            with open(f"{e.OUT}/{step.__name__}-error.txt", "w") as f:
                f.write(repr(error))
        reset_home()


if __name__ == "__main__":
    main()
