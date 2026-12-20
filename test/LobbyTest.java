// Kyto Mouse Pro tests of the lobby (pointer) / match (camera) switch.
import org.kyto.mouse.core.*;

public class LobbyTest {
    static Profile prof(String settings) {
        return Profile.fromJson("{\"name\":\"t\",\"settings\":{" + settings + "},\"items\":["
                + "{\"type\":\"stick\",\"up\":\"W\",\"left\":\"A\",\"down\":\"S\",\"right\":\"D\",\"x\":0.2,\"y\":0.7,\"r\":0.1},"
                + "{\"type\":\"look\",\"x\":0.7,\"y\":0.5,\"r\":0.2},"
                + "{\"type\":\"tap\",\"key\":\"F\",\"mode\":\"tap\",\"x\":0.8,\"y\":0.8}]}");
    }

    static void run() {
        EngineTest.lobbyOn = true;

        // ---------- starts in the lobby: pointer on, mouse moves the pointer, left click taps
        EngineTest.setup(prof(""));
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: starts in the lobby");
        EngineTest.check(EngineTest.host.curVisible, "lobby: the pointer is shown");
        EngineTest.eng.mouseMove(10, 0);
        EngineTest.ticks(24);
        EngineTest.check(EngineTest.rec.take().equals("[]"), "lobby: moving the mouse does not turn the camera");
        EngineTest.check(Math.abs(EngineTest.host.cx - 1015) < 1.5, "lobby: pointer moved " + EngineTest.host.cx);
        EngineTest.eng.key(EngineTest.K("MOUSE_LEFT"), 1);
        EngineTest.eq(EngineTest.rec.take(), "[DOWN[0@1015,500]]", "lobby: left click taps under the pointer");
        EngineTest.eng.key(EngineTest.K("MOUSE_LEFT"), 0);
        EngineTest.eq(EngineTest.rec.take(), "[UP[0@1015,500]]", "lobby: left click released");

        // ---------- the pointer key does nothing in the lobby (the pointer is always there)
        EngineTest.eng.key(EngineTest.K("LEFTALT"), 1);
        EngineTest.eng.key(EngineTest.K("LEFTALT"), 0);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: the pointer key changes nothing");

        // ---------- walking starts the match: pointer gone, the key goes on to the joystick, the mouse turns the camera
        EngineTest.eng.key(EngineTest.K("W"), 1);
        EngineTest.eq(EngineTest.eng.mode(), Engine.GAME, "match: W starts the match");
        EngineTest.check(!EngineTest.host.curVisible, "match: the pointer is gone");
        String s = EngineTest.rec.take();
        EngineTest.check(s.contains("DOWN[0@400,700]"), "match: the same W press moves the joystick " + s);
        EngineTest.eng.mouseMove(10, 0);
        EngineTest.ticks(8);
        s = EngineTest.rec.take();
        EngineTest.check(s.contains("DOWN") && s.contains("MOVE"), "match: the mouse turns the camera " + s);
        EngineTest.eng.key(EngineTest.K("W"), 0);

        // ---------- the mode key goes back to the lobby (fingers are lifted) and forth again
        EngineTest.rec.take();
        EngineTest.eng.key(EngineTest.K("F2"), 1);
        EngineTest.eng.key(EngineTest.K("F2"), 0);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: F2 goes back to the lobby");
        EngineTest.check(EngineTest.host.curVisible, "lobby: pointer is back");
        s = EngineTest.rec.take();
        EngineTest.check(s.contains("UP"), "lobby: the camera finger was lifted " + s);
        EngineTest.eng.key(EngineTest.K("F2"), 1);
        EngineTest.eng.key(EngineTest.K("F2"), 0);
        EngineTest.eq(EngineTest.eng.mode(), Engine.GAME, "match: F2 starts the match");

        // ---------- the menu switch
        EngineTest.eng.setLobby(true);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: set from the menu");
        EngineTest.eng.setLobby(false);
        EngineTest.eq(EngineTest.eng.mode(), Engine.GAME, "match: set from the menu");
        EngineTest.eng.setLobby(true);

        // ---------- pause and resume, changed profile and typing keep you in the lobby
        EngineTest.eng.setPaused(true);
        EngineTest.eq(EngineTest.eng.mode(), Engine.PAUSED, "lobby: paused");
        EngineTest.eng.setPaused(false);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: resume goes back to the lobby");
        EngineTest.check(EngineTest.host.curVisible, "lobby: pointer back after resume");
        EngineTest.eng.setProfile(prof("\"sensX\":2"));
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: a changed profile keeps the lobby");
        EngineTest.check(EngineTest.host.curVisible, "lobby: pointer still there after a profile change");
        EngineTest.eng.setTyping(true);
        EngineTest.eq(EngineTest.eng.mode(), Engine.TYPING, "lobby: typing");
        EngineTest.eng.setTyping(false);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: back from typing");
        EngineTest.check(EngineTest.host.curVisible, "lobby: pointer after typing");

        // ---------- a key that is not for walking does not start the match
        EngineTest.rec.take();
        EngineTest.eng.key(EngineTest.K("F"), 1);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "lobby: F (a tap key) stays in the lobby");
        EngineTest.eng.key(EngineTest.K("F"), 0);

        // ---------- turned off: straight into the match, F2 still switches
        EngineTest.setup(prof("\"autoLobby\":false"));
        EngineTest.eq(EngineTest.eng.mode(), Engine.GAME, "autoLobby off: starts in the match");
        EngineTest.eng.key(EngineTest.K("F2"), 1);
        EngineTest.eng.key(EngineTest.K("F2"), 0);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "autoLobby off: F2 still opens the lobby");
        EngineTest.eng.key(EngineTest.K("W"), 1);
        EngineTest.eq(EngineTest.eng.mode(), Engine.LOBBY, "autoLobby off: W does not leave the lobby by itself");

        // ---------- stopping mapping resets everything
        EngineTest.eng.setActive(false);
        EngineTest.eq(EngineTest.eng.mode(), Engine.OFF, "off");

        EngineTest.lobbyOn = false;
    }
}
