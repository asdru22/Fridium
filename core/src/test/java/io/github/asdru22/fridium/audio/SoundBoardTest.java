package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SoundBoardTest {
    private static final SoundRef STEP = new SoundRef("test/step", List.of("test/step_0", "test/step_1"));
    private static final SoundRef BELL = new SoundRef("test/bell", List.of("test/bell"));

    private record Played(String file, float volume, float pitch, float pan) {
    }

    private final List<Played> played = new ArrayList<>();
    private long now = 1000;
    private float loudness = 1;
    private final SoundBoard board = new SoundBoard((file, volume, pitch, pan) ->
        played.add(new Played(file, volume, pitch, pan)), new SplittableRandom(1), () -> now, () -> loudness);

    private void playOften(SoundRef sound) {
        for (int i = 0; i < 500; i++) {
            board.play(sound);
            now += SoundBoard.WINDOW;
        }
        assertEquals(500, played.size());
    }

    @Test
    void picksEveryVariant() {
        playOften(STEP);
        assertEquals(Set.copyOf(STEP.files()), played.stream().map(Played::file).collect(Collectors.toSet()));
    }

    @Test
    void shiftsThePitchBothWaysWithinTheSpread() {
        for (var sound : List.of(STEP, Sounds.COMBAT_HIT)) {
            played.clear();
            playOften(sound);
            float spread = PitchSpread.of(sound);
            var pitches = played.stream().mapToDouble(Played::pitch).summaryStatistics();
            assertTrue(pitches.getMin() >= 1 - spread - 1e-6 && pitches.getMin() < 1 - spread * 0.8, sound.name());
            assertTrue(pitches.getMax() <= 1 + spread + 1e-6 && pitches.getMax() > 1 + spread * 0.8, sound.name());
        }
    }

    @Test
    void leavesOutASoundThatJustPlayedOften() {
        for (int i = 0; i < 10; i++) board.play(STEP);
        assertEquals(SoundBoard.MAX_AT_ONCE, played.size());

        board.play(BELL);
        assertEquals(SoundBoard.MAX_AT_ONCE + 1, played.size(), "another sound still plays");

        now += SoundBoard.WINDOW;
        board.play(STEP);
        assertEquals(SoundBoard.MAX_AT_ONCE + 2, played.size(), "it plays again later");
    }

    @Test
    void followsThePlayersVolume() {
        loudness = 0.5f;
        board.play(STEP, 0.5f, 0);
        assertEquals(0.25f, played.getFirst().volume());
        loudness = 0;
        board.play(BELL);
        assertEquals(1, played.size());
    }

    @Test
    void aSilentSoundDoesNotCount() {
        for (int i = 0; i < 10; i++) board.play(STEP, 0, 0);
        assertTrue(played.isEmpty());
        board.play(STEP, 0.5f, -0.3f);
        assertEquals(0.5f, played.getFirst().volume());
        assertEquals(-0.3f, played.getFirst().pan());
    }
}
