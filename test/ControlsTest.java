// Kyto Mouse Pro tests of the extra controls (swipe, wheel, aim, free look, auto-tap, actions, typing, recoil, poll rate, macro triggers).
import org.kyto.mouse.core.*;

public class ControlsTest {
    static Profile prof(String items, String settings) {
        return Profile.fromJson("{\"name\":\"t\",\"settings\":{" + settings + "},\"items\":[" + items + "]}");
    }

    static int lastY(String s) {
        int i = s.lastIndexOf(',');
        int j = s.indexOf(']', i);
        return Integer.parseInt(s.substring(i + 1, j));
    }

    static void run() {
        int K_F = EngineTest.K("F");

        // ---------- swipe, tap mode: down at the start, glides, up at the end
        EngineTest.setup(prof("{\"type\":\"swipe\",\"key\":\"Q\",\"mode\":\"tap\",\"x\":0.1,\"y\":0.5,\"x2\":0.3,\"y2\":0.5,\"ms\":100}", ""));
        EngineTest.eng.key(EngineTest.K("Q"), 1);
        EngineTest.check(EngineTest.rec.take().equals("[DOWN[0@200,500]]"), "swipe: finger down at the start");
        EngineTest.ticks(160);
        String s = EngineTest.rec.take();
        EngineTest.check(s.contains("MOVE[0@") && s.endsWith("UP[0@600,500]]"), "swipe: glides and lifts at the end " + s);
        EngineTest.eng.key(EngineTest.K("Q"), 0);

        // ---------- swipe, hold mode: stays until the key is released
        EngineTest.setup(prof("{\"type\":\"swipe\",\"key\":\"Q\",\"mode\":\"hold\",\"x\":0.1,\"y\":0.5,\"x2\":0.3,\"y2\":0.5,\"ms\":100}", ""));
        EngineTest.eng.key(EngineTest.K("Q"), 1);
        EngineTest.ticks(160);
        s = EngineTest.rec.take();
        EngineTest.check(s.contains("MOVE[0@600,500]") && !s.contains("UP"), "swipe hold: reaches the end and stays " + s);
        EngineTest.eng.key(EngineTest.K("Q"), 0);
        EngineTest.eq(EngineTest.rec.take(), "[UP[0@600,500]]", "swipe hold: key released lifts the finger");

        // ---------- wheel: one notch up = a short swipe (finger moves down, like scrolling a page)
        EngineTest.setup(prof("{\"type\":\"wheel\",\"x\":0.5,\"y\":0.5,\"r\":0.1,\"ms\":100}", ""));
        EngineTest.eng.wheel(1);
        EngineTest.check(EngineTest.rec.take().equals("[DOWN[0@1000,500]]"), "wheel: finger down in the middle");
        EngineTest.ticks(160);
        s = EngineTest.rec.take();
        EngineTest.check(s.endsWith("UP[0@1000,600]]"), "wheel up: moves 100 px down and lifts " + s);
        EngineTest.eng.wheel(-1);
        EngineTest.ticks(160);
        s = EngineTest.rec.take();
        EngineTest.check(s.endsWith("UP[0@1000,400]]"), "wheel down: moves 100 px up " + s);

        // ---------- aim (skill): finger goes down on the skill button, the mouse moves it inside a circle
        EngineTest.setup(prof("{\"type\":\"aim\",\"key\":\"E\",\"x\":0.8,\"y\":0.8,\"r\":0.1,\"scale\":1}", ""));
        EngineTest.eng.key(EngineTest.K("E"), 1);
        EngineTest.eq(EngineTest.rec.take(), "[DOWN[0@1600,800]]", "aim: finger on the skill button");
        EngineTest.eng.mouseMove(30, 0);
        EngineTest.eq(EngineTest.rec.take(), "[MOVE[0@1630,800]]", "aim: mouse moves the finger");
        EngineTest.eng.mouseMove(500, 0);
        EngineTest.eq(EngineTest.rec.take(), "[MOVE[0@1700,800]]", "aim: stays inside the circle");
        EngineTest.eng.key(EngineTest.K("E"), 0);
        EngineTest.eq(EngineTest.rec.take(), "[UP[0@1700,800]]", "aim: key released casts the skill");

        // ---------- free look: camera finger of its own while the key is held; the normal look is lifted
        EngineTest.setup(prof("{\"type\":\"look\",\"x\":0.7,\"y\":0.5,\"r\":0.25},{\"type\":\"freelook\",\"key\":\"V\",\"x\":0.5,\"y\":0.5,\"r\":0.2,\"scale\":1}", ""));
        EngineTest.eng.mouseMove(10, 0);
        EngineTest.ticks(8);
        EngineTest.check(EngineTest.rec.take().contains("DOWN[0@1400,500]"), "look: normal camera at the look area");
        EngineTest.eng.key(EngineTest.K("V"), 1);
        EngineTest.eq(EngineTest.rec.take(), "[UP[0@1410,500]]", "free look: the normal camera finger is lifted");
        EngineTest.eng.mouseMove(10, 0);
        EngineTest.ticks(8);
        s = EngineTest.rec.take();
        EngineTest.check(s.contains("DOWN[0@1000,500]") && s.contains("MOVE[0@1010,500]"), "free look: own finger in its own area " + s);
        EngineTest.eng.key(EngineTest.K("V"), 0);
        EngineTest.eq(EngineTest.rec.take(), "[UP[0@1010,500]]", "free look: finger lifted when the key is released");

        // ---------- auto-tap (turbo)
        EngineTest.setup(prof("{\"type\":\"turbo\",\"key\":\"F\",\"mode\":\"hold\",\"x\":0.5,\"y\":0.5,\"ms\":100}", ""));
        EngineTest.eng.key(K_F, 1);
        EngineTest.ticks(350);
        s = EngineTest.rec.take();
        int downs = s.split("DOWN", -1).length - 1;
        EngineTest.check(downs >= 3 && downs <= 4, "turbo: taps again and again while held, got " + downs + " " + s);
        EngineTest.eng.key(K_F, 0);
        EngineTest.ticks(200);
        s = EngineTest.rec.take();
        EngineTest.check(!s.contains("DOWN"), "turbo: stops when the key is released " + s);

        // ---------- action keys (music, home ...)
        EngineTest.setup(prof("{\"type\":\"act\",\"key\":\"F6\",\"action\":\"play_pause\"},{\"type\":\"act\",\"key\":\"F7\",\"action\":\"back\"}", ""));
        EngineTest.eng.key(EngineTest.K("F6"), 1);
        EngineTest.eng.key(EngineTest.K("F6"), 0);
        EngineTest.eng.key(EngineTest.K("F7"), 1);
        EngineTest.eng.key(EngineTest.K("F7"), 0);
        EngineTest.eq(EngineTest.host.keys.toString(), "[85v, 85^, 4v, 4^]", "act: play/pause and back as Android keys");

        // ---------- type with the keyboard
        EngineTest.setup(prof("{\"type\":\"tap\",\"key\":\"A\",\"mode\":\"hold\",\"x\":0.5,\"y\":0.5}", "\"typeKey\":\"ENTER\""));
        EngineTest.eng.key(EngineTest.K("ENTER"), 1);
        EngineTest.eng.key(EngineTest.K("ENTER"), 0);
        EngineTest.eq(EngineTest.host.mode, Engine.TYPING, "typing: the type key switches it on");
        EngineTest.eng.key(EngineTest.K("A"), 1);
        EngineTest.eng.key(EngineTest.K("A"), 0);
        EngineTest.eng.mouseMove(50, 50);
        EngineTest.ticks(40);
        EngineTest.eq(EngineTest.rec.take(), "[]", "typing: the keys do not touch the screen, the mouse does nothing");
        EngineTest.eq(EngineTest.host.keys.toString(), "[29v, 29^]", "typing: A goes to Android as a key");
        EngineTest.eng.key(EngineTest.K("ESC"), 1);
        EngineTest.eng.key(EngineTest.K("ESC"), 0);
        EngineTest.eq(EngineTest.host.mode, Engine.GAME, "typing: ESC goes back to the game");
        EngineTest.eng.key(EngineTest.K("A"), 1);
        EngineTest.check(EngineTest.rec.take().contains("DOWN"), "typing off: A is a game key again");

        // ---------- poll rate: at most 100 updates a second
        EngineTest.setup(prof("{\"type\":\"look\",\"x\":0.7,\"y\":0.5,\"r\":0.25}", "\"pollHz\":100"));
        EngineTest.eng.mouseMove(5, 0);
        EngineTest.eng.mouseMove(5, 0);
        EngineTest.ticks(8);
        EngineTest.check(EngineTest.rec.take().endsWith("MOVE[0@1405,500]]"), "poll rate: the second update waits");
        EngineTest.ticks(8);
        EngineTest.check(EngineTest.rec.take().endsWith("MOVE[0@1410,500]]"), "poll rate: ... and arrives later, nothing is lost");

        // ---------- recoil control: while the key is held the camera is pulled down
        EngineTest.setup(prof("{\"type\":\"look\",\"x\":0.7,\"y\":0.5,\"r\":0.25},{\"type\":\"recoil\",\"key\":\"MOUSE_LEFT\",\"vx\":0,\"vy\":100}", ""));
        EngineTest.eng.key(KeyCodes.BTN_LEFT, 1);
        EngineTest.ticks(208);
        s = EngineTest.rec.take();
        int y = lastY(s);
        EngineTest.check(s.contains("DOWN[0@1400,500]") && y >= 518 && y <= 522, "recoil: camera pulled down about 20 px in 200 ms, got y " + y);
        EngineTest.eng.key(KeyCodes.BTN_LEFT, 0);
        EngineTest.ticks(300);
        s = EngineTest.rec.take();
        EngineTest.check(s.endsWith("UP[0@1400," + y + "]]") || s.contains("UP"), "recoil: stops, the camera finger lifts when idle " + s);

        // ---------- macro triggers: release, both, loop, stop key
        String mac = "\"script\":\"tap 0.5 0.5 30\"";
        EngineTest.setup(prof("{\"type\":\"macro\",\"key\":\"F\",\"trigger\":\"release\"," + mac + "}", ""));
        EngineTest.eng.key(K_F, 1);
        EngineTest.ticks(80);
        EngineTest.eq(EngineTest.rec.take(), "[]", "macro release: nothing on press");
        EngineTest.eng.key(K_F, 0);
        EngineTest.ticks(80);
        EngineTest.check(EngineTest.rec.take().contains("DOWN[0@1000,500]"), "macro release: runs when the key is released");

        EngineTest.setup(prof("{\"type\":\"macro\",\"key\":\"F\",\"trigger\":\"both\"," + mac + "}", ""));
        EngineTest.eng.key(K_F, 1);
        EngineTest.ticks(80);
        int n1 = EngineTest.rec.take().split("DOWN", -1).length - 1;
        EngineTest.eng.key(K_F, 0);
        EngineTest.ticks(80);
        int n2 = EngineTest.rec.take().split("DOWN", -1).length - 1;
        EngineTest.check(n1 == 1 && n2 == 1, "macro both: once on press and once on release, got " + n1 + "/" + n2);

        EngineTest.setup(prof("{\"type\":\"macro\",\"key\":\"F\",\"trigger\":\"loop\",\"stopKey\":\"X\"," + mac + "}", ""));
        EngineTest.eng.key(K_F, 1);
        EngineTest.ticks(300);
        EngineTest.check(EngineTest.rec.take().split("DOWN", -1).length - 1 >= 3, "macro loop: repeats while held");
        EngineTest.eng.key(EngineTest.K("X"), 1);
        EngineTest.rec.take();
        EngineTest.ticks(300);
        EngineTest.eq(EngineTest.rec.take(), "[]", "macro: the stop key ends the loop");

        // ---------- profile JSON keeps every new field
        Profile p = prof("{\"type\":\"swipe\",\"key\":\"Q\",\"mode\":\"hold\",\"x\":0.1,\"y\":0.2,\"x2\":0.3,\"y2\":0.4,\"ms\":250},"
                + "{\"type\":\"wheel\",\"mode\":\"invert\",\"x\":0.5,\"y\":0.5,\"r\":0.2,\"ms\":90},"
                + "{\"type\":\"aim\",\"key\":\"E\",\"x\":0.8,\"y\":0.7,\"r\":0.15,\"scale\":1.5},"
                + "{\"type\":\"freelook\",\"key\":\"V\",\"x\":0.5,\"y\":0.5,\"r\":0.2,\"scale\":0.5},"
                + "{\"type\":\"turbo\",\"key\":\"F\",\"mode\":\"toggle\",\"x\":0.4,\"y\":0.4,\"r\":0.05,\"ms\":80},"
                + "{\"type\":\"act\",\"key\":\"F6\",\"action\":\"next\"},"
                + "{\"type\":\"recoil\",\"key\":\"MOUSE_LEFT\",\"vx\":-10,\"vy\":120},"
                + "{\"type\":\"macro\",\"key\":\"G\",\"trigger\":\"loop\",\"script\":\"tap 0.1 0.1\",\"stopKey\":\"H\"}",
                "\"pollHz\":250,\"hintColor\":\"#19E3B1\",\"hintAlpha\":99,\"typeKey\":\"ENTER\",\"showTouches\":true");
        String j1 = p.toJson();
        String j2 = Profile.fromJson(j1).toJson();
        EngineTest.eq(j2, j1, "profile: new item types and settings survive a JSON round trip");
        EngineTest.check(j1.contains("\"pollHz\":250") && j1.contains("#19E3B1") && j1.contains("\"vy\":120") && j1.contains("\"x2\":0.3"), "profile: fields are written " + j1);

        // ---------- Android key table
        EngineTest.eq(AndroidKeys.map(EngineTest.K("A")), 29, "keys: A");
        EngineTest.eq(AndroidKeys.map(EngineTest.K("Z")), 54, "keys: Z");
        EngineTest.eq(AndroidKeys.map(EngineTest.K("0")), 7, "keys: 0");
        EngineTest.eq(AndroidKeys.map(EngineTest.K("1")), 8, "keys: 1");
        EngineTest.eq(AndroidKeys.map(EngineTest.K("ENTER")), 66, "keys: enter");
        EngineTest.eq(AndroidKeys.map(EngineTest.K("F12")), 142, "keys: F12");
        EngineTest.eq(AndroidKeys.map(KeyCodes.BTN_LEFT), -1, "keys: a mouse button is not a key");
        EngineTest.eq(AndroidKeys.action("play_pause"), 85, "action: play/pause");
        EngineTest.eq(AndroidKeys.action("recents"), 187, "action: recents");
        EngineTest.eq(AndroidKeys.action("nonsense"), -1, "action: unknown");
    }
}
