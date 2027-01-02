package com.cem.create_circuit.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import static com.cem.create_circuit.logic.PictureChip.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The chip that fills columns of the picture so that the processor does not have to. */
final class PictureChipTest {

    private static final Art ART = (texture, u, v) -> u + v & 15;
    private PictureChip chip;

    @BeforeEach
    void fresh() {
        chip = new PictureChip(ART);
        set(LIGHT, 15);
    }

    private void set(int... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            chip.write(pairs[i], pairs[i + 1]);
        }
    }

    private int at(int x, int y) {
        return tone(chip.front(), x, y);
    }

    private void fill(int tone) {
        set(X, 0, TOP, 0, BOTTOM, HEIGHT, WIDE, WIDTH, TONE, tone, GO, FILL);
    }

    @Test
    void lightMakesTonesDarker() {
        assertEquals(12, shade(12, 15));
        assertEquals(4, shade(12, 5));
        assertEquals(2, shade(12, 2));
        assertEquals(0, shade(15, 0));
    }

    @Test
    void thePictureChangesOnlyWhenItIsShown() {
        set(X, 3, TOP, 2, BOTTOM, 5, WIDE, 2, TONE, 9);
        assertEquals(6, chip.write(GO, FILL));
        assertEquals(0, at(3, 2));
        chip.write(GO, SHOW);
        assertEquals(9, at(3, 2));
        assertEquals(9, at(4, 4));
        assertEquals(0, at(2, 2));
        assertEquals(0, at(5, 2));
        assertEquals(0, at(3, 5));
        assertEquals(0, at(3, 1));
    }

    @Test
    void fatDotsTakeTheirUpperLeftCorner() {
        set(X, 4, TOP, 6, BOTTOM, 7, WIDE, 1, TONE, 9, GO, FILL);
        set(X, 7, TOP, 7, BOTTOM, 8, WIDE, 1, TONE, 15, GO, FILL);
        set(GRAIN, 2, GO, SHOW);
        for (int i = 0; i < 4; i++) {
            assertEquals(9, at(4 + i % 2, 6 + i / 2));
            assertEquals(0, at(6 + i % 2, 6 + i / 2), "between the corners nothing is seen");
        }
        set(GRAIN, 0, GO, SHOW);
        assertEquals(0, at(5, 6), "what was painted stays as it was");
        assertEquals(15, at(7, 7));
    }

    @Test
    void fewTonesAreMixedAsACheckerboard() {
        fill(7); // between 5 and 10
        set(GRAIN, 2 + 4 * 256, GO, SHOW);
        assertEquals(5, at(0, 0));
        assertEquals(10, at(2, 0));
        assertEquals(10, at(0, 2));
        assertEquals(5, at(3, 3));
        for (int tone : new int[]{0, 5, 10, 15}) {
            fill(tone);
            chip.write(GO, SHOW);
            assertEquals(tone, at(0, 0));
            assertEquals(tone, at(2, 0), "a tone that there is stays plain");
        }
    }

    @Test
    void strangeGrainsDoNoHarm() {
        fill(6);
        for (int grain : new int[]{1, 3, 7, 255, 256, 1 + 99 * 256, 65535}) {
            set(GRAIN, grain, GO, SHOW);
            assertTrue(at(159, 99) <= 15);
        }
        set(GRAIN, 1, GO, SHOW);
        assertEquals(6, at(159, 99));
    }

    @Test
    void columnsAreAsWideAsTheDots() {
        set(GRAIN, 2, X, 10, SCALE, 256, ABOVE_PLANE, 20, GROUND_PLANE, -20 & 0xFFFF, STEP, 256);
        chip.write(GO, COLUMN);
        set(TEXTURE, 1);
        chip.write(GO, COLUMN);
        set(X, 14, TOP, 0, BOTTOM, VIEW, WIDE, 2, TONE, 3, GO, FILL, GO, SHOW);
        assertEquals(3, at(14, 40));
        assertTrue(at(12, 40) > 0, "the second column lies two dots to the right");
    }

    @Test
    void aWallBehindTheEdgesKeepsItsTexture() {
        set(X, 7, TOP, -1000 & 0xFFFF, BOTTOM, 1000, U, 0, V, 0, STEP, 64);
        assertEquals(VIEW, chip.write(GO, WALL));
        chip.write(GO, SHOW);
        assertEquals(250 % 64 & 15, at(7, 0));
        assertEquals((1083 * 64 >> 8) % 64 & 15, at(7, 83));
        assertEquals(0, at(7, 84), "the panel below stays");
    }

    @Test
    void aWallUsesItsColumnAndLight() {
        set(X, 159, TOP, 10, BOTTOM, 20, U, 64 + 12, V, 0, STEP, 0, LIGHT, 5);
        assertEquals(10, chip.write(GO, WALL));
        chip.write(GO, SHOW);
        assertEquals(4, at(159, 10));
        assertEquals(0, at(159, 9));
        assertEquals(0, at(159, 20));
    }

    @Test
    void nothingIsDrawnOutside() {
        for (int x : new int[]{160, 65535}) {
            for (int what : new int[]{WALL, FLAT, FILL}) {
                set(X, x, TOP, 0, BOTTOM, 80, WIDE, 1, TONE, 5, PLANE, 40);
                assertEquals(0, chip.write(GO, what), what + " at " + x);
            }
        }
        set(X, 5, TOP, 50, BOTTOM, 40);
        for (int what : new int[]{WALL, FLAT, FILL}) {
            assertEquals(0, chip.write(GO, what));
        }
        set(X, 150, TOP, 0, BOTTOM, 65535, WIDE, 65535);
        assertEquals(0, chip.write(GO, FILL), "65535 is -1 down here");
        set(BOTTOM, 32767);
        assertEquals(10 * HEIGHT, chip.write(GO, FILL));
        assertEquals(0, chip.write(99, 7) + chip.write(GO, 77) + chip.write(-1, 1));
    }

    @Test
    void theFloorLiesWhereTheCameraLooks() {
        PictureChip c = new PictureChip((t, u, v) -> u == 13 && v == 0 ? 15 : 1);
        int[] plan = {LIGHT, 15, X, 80, TOP, 83, BOTTOM, 84, CAM_X, 0, CAM_Y, 0, ANGLE, 0, PLANE, -40 & 0xFFFF, GO, FLAT, GO, SHOW};
        for (int i = 0; i < plan.length; i += 2) {
            c.write(plan[i], plan[i + 1]);
        }
        assertEquals(15, tone(c.front(), 80, 83), "77 units ahead");
        // a quarter turn later the same place is ahead on the other axis
        PictureChip d = new PictureChip((t, u, v) -> v == 13 && u == 0 ? 15 : 1);
        plan[13] = 16384;
        for (int i = 0; i < plan.length; i += 2) {
            d.write(plan[i], plan[i + 1]);
        }
        assertEquals(15, tone(d.front(), 80, 83));
    }

    @Test
    void floorAndCeilingStayOnTheirSideOfTheHorizon() {
        fill(0);
        PictureChip c = new PictureChip((t, u, v) -> 8);
        for (int plane : new int[]{-41 & 0xFFFF, 87}) {
            int[] plan = {LIGHT, 15, X, 20, TOP, 0, BOTTOM, 84, PLANE, plane, GO, FLAT};
            for (int i = 0; i < plan.length - 2; i += 2) {
                c.write(plan[i], plan[i + 1]);
            }
            assertEquals(42, c.write(GO, FLAT));
        }
        c.write(PLANE, 0);
        assertEquals(0, c.write(GO, FLAT));
    }

    @Test
    void aHalfDrawnPictureIsSavedToo() throws IOException {
        fill(7);
        chip.write(GO, SHOW);
        fill(3);
        set(X, 9, TOP, 9, TONE, 12);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        chip.save(new DataOutputStream(out));
        PictureChip other = new PictureChip(ART);
        other.load(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        assertArrayEquals(chip.front(), other.front());
        assertEquals(7, tone(other.front(), 0, 0));
        for (PictureChip c : new PictureChip[]{chip, other}) {
            c.write(WIDE, 1);
            c.write(GO, FILL);
            c.write(GO, SHOW);
        }
        assertArrayEquals(chip.front(), other.front());
        assertEquals(12, tone(other.front(), 9, 9));
        assertEquals(3, tone(other.front(), 0, 0));
    }

    /** A figure goes in front of what comes later, and only into the columns that are open to it. */
    @Test
    void aFigureHidesWhatIsDrawnLater() {
        PictureChip c = new PictureChip((t, u, v) -> t == 2 ? 3 : u % 2 == 0 ? HOLE : 9);
        int[] plan = {LIGHT, 15, TEXTURE, 1, X, -2 & 0xFFFF, TOP, 60, BOTTOM, 90, WIDE, 10, U, 0, V, 0, STEP, 256, FROM, 0, UNTIL, 6, GO, FIGURE,
                X, 0, TEXTURE, 2, SCALE, 256, ABOVE_PLANE, 50, GROUND_PLANE, -50 & 0xFFFF, GO, COLUMN, GO, COLUMN, GO, SHOW};
        for (int i = 0; i < plan.length; i += 2) {
            c.write(plan[i], plan[i + 1]);
        }
        assertEquals(3, tone(c.front(), 0, 70), "a hole of the figure");
        assertEquals(9, tone(c.front(), 1, 70));
        assertEquals(3, tone(c.front(), 1, 59));
        assertEquals(9, tone(c.front(), 5, 83));
        assertEquals(0, tone(c.front(), 7, 70), "behind the last column");
        assertEquals(0, tone(c.front(), 1, 84), "the panel below stays");
    }

    @Test
    void aPictureIsPlacedAnywhereAndCutAtTheEdges() {
        PictureChip c = new PictureChip((t, u, v) -> u < 8 ? HOLE : t + v & 15);
        int[] plan = {LIGHT, 15, TEXTURE, 2, X, 150, TOP, 90, U, 4, V, 3 << 8, STEP, 256, WIDE, 20, BOTTOM, 120, GO, PICTURE};
        int painted = 0;
        for (int i = 0; i < plan.length; i += 2) {
            painted += c.write(plan[i], plan[i + 1]);
        }
        assertEquals(100, painted);
        c.write(GO, SHOW);
        assertEquals(0, tone(c.front(), 153, 92));
        assertEquals(7, tone(c.front(), 154, 92));
        for (int[] out : new int[][]{{160, 0, 20}, {-30, 0, 20}, {0, -20, 0}, {0, 100, 120}, {5, 9, 9}}) {
            c.write(X, out[0] & 0xFFFF);
            c.write(TOP, out[1] & 0xFFFF);
            c.write(BOTTOM, out[2]);
            assertEquals(0, c.write(GO, PICTURE));
        }
        // twice as large
        int[] large = {X, -2 & 0xFFFF, TOP, -2 & 0xFFFF, U, 8, V, 0, STEP, 128, WIDE, 12, BOTTOM, 10, GO, PICTURE, GO, SHOW};
        for (int i = 0; i < large.length; i += 2) {
            c.write(large[i], large[i + 1]);
        }
        assertEquals(3, tone(c.front(), 0, 0));
        assertEquals(3, tone(c.front(), 9, 1));
        assertEquals(4, tone(c.front(), 0, 2));
    }

    /** One command for a whole column gives the same dots as one for each of its pieces. */
    @Test
    void aColumnIsItsPiecesAtOnce() {
        PictureChip.Art art = (t, u, v) -> t * 5 + u + v * 3 & 15;
        java.util.Random random = new java.util.Random(4);
        for (int i = 0; i < 400; i++) {
            PictureChip one = new PictureChip(art), many = new PictureChip(art);
            int up = 1 + random.nextInt(150), down = -1 - random.nextInt(100), scale = random.nextInt(900), step = random.nextInt(1500);
            int nextUp = random.nextInt(200) - 30, nextDown = nextUp - random.nextInt(160) + 20;
            boolean open = i % 2 == 0;
            int[] same = {X, i % WIDTH, LIGHT, 9 + i % 7, FOG, i % 3 * 8, CAM_X, i * 7, CAM_Y, i * 3, ANGLE, i * 999 & 0xFFFF, STEP, step, U, i};
            for (int k = 0; k < same.length; k += 2) {
                one.write(same[k], same[k + 1]);
                many.write(same[k], same[k + 1]);
            }
            int[] all = {SCALE, scale, TEXTURE, 3, ABOVE, 1, ABOVE_PLANE, up, GROUND, 2, GROUND_PLANE, down, HOLE_ABOVE, nextUp, HOLE_GROUND, nextDown};
            for (int k = 0; k < all.length; k += 2) {
                one.write(all[k], all[k + 1] & 0xFFFF);
            }
            int top = 42 - (up * scale >> 8), low = 42 - (down * scale >> 8);
            int holeTop = Math.clamp(42 - (nextUp * scale >> 8), top, low), holeLow = Math.clamp(42 - (nextDown * scale >> 8), holeTop, low);
            int[][] pieces = {{TEXTURE, 1, PLANE, up, TOP, 0, BOTTOM, top, GO, FLAT}, {TEXTURE, 2, PLANE, down, TOP, low, BOTTOM, 84, GO, FLAT},
                    {TEXTURE, 3, V, 0, TOP, top, BOTTOM, low, GO, WALL}};
            if (open) {
                pieces[2] = new int[]{TEXTURE, 3, V, (nextUp - up) * 256, TOP, top, BOTTOM, holeTop, GO, WALL, V, 0, TOP, holeLow, BOTTOM, low, GO, WALL};
            }
            int painted = one.write(GO, open ? OPENING : COLUMN), sum = 0;
            for (int[] piece : pieces) {
                for (int k = 0; k < piece.length; k += 2) {
                    sum += many.write(piece[k], piece[k + 1] & 0xFFFF);
                }
            }
            assertEquals(sum, painted, "column " + i);
            one.write(GO, SHOW);
            many.write(GO, SHOW);
            assertArrayEquals(many.front(), one.front(), "column " + i);
        }
    }

    /** What is farther away is only seen through the hole; the next picture starts with every dot free. */
    @Test
    void whatIsNearHidesWhatIsFar() {
        set(SCALE, 256, ABOVE_PLANE, 40, GROUND_PLANE, -40 & 0xFFFF, HOLE_ABOVE, 20, HOLE_GROUND, -10 & 0xFFFF);
        assertEquals(84 - 30, chip.write(GO, OPENING));
        set(X, 0, SCALE, 128);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PictureChip other = new PictureChip(ART);
        try {
            chip.save(new DataOutputStream(out));
            other.load(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        assertEquals(30, chip.write(GO, COLUMN));
        assertEquals(30, other.write(GO, COLUMN), "a saved chip knows what is hidden");
        set(X, 0);
        assertEquals(0, chip.write(GO, COLUMN));
        set(X, 0, GO, SHOW);
        assertEquals(84, chip.write(GO, COLUMN));
    }

    /** Every column moves the place for the next one on. */
    @Test
    void columnsGoOnToTheRight() {
        set(X, 158, SCALE, 256, ABOVE_PLANE, 40, GROUND_PLANE, -40 & 0xFFFF);
        assertEquals(84, chip.write(GO, COLUMN));
        assertEquals(84, chip.write(GO, COLUMN));
        assertEquals(0, chip.write(GO, COLUMN));
    }

    /** The sky turns with the eye and has no distance. */
    @Test
    void theSkyTurnsWithTheEye() {
        PictureChip c = new PictureChip((t, u, v) -> t == 9 ? u & 15 : 0);
        int[] plan = {LIGHT, 3, FOG, 200, X, 0, SCALE, 0, ABOVE, SKY + 9, ABOVE_PLANE, 40, GROUND_PLANE, -40 & 0xFFFF, ANGLE, 640, GO, COLUMN, GO, SHOW};
        for (int i = 0; i < plan.length; i += 2) {
            c.write(plan[i], plan[i + 1]);
        }
        assertEquals(5, tone(c.front(), 0, 0));
        assertEquals(5, tone(c.front(), 0, 41));
    }

    @Test
    void fogMakesWhatIsFarDarker() {
        PictureChip c = new PictureChip((t, u, v) -> 15);
        // 80 units away the texture goes on by one dot in every row
        int[] plan = {LIGHT, 12, FOG, 16, X, 0, TOP, 0, BOTTOM, 84, V, 0, STEP, 256, GO, WALL, X, 1, STEP, 2560, GO, WALL, GO, SHOW};
        for (int i = 0; i < plan.length; i += 2) {
            c.write(plan[i], plan[i + 1]);
        }
        assertEquals(7, tone(c.front(), 0, 5), "80 * 16 / 256 = 5 less");
        assertEquals(2, tone(c.front(), 1, 5), "never quite black");
    }

    @Test
    void resetMakesItBlack() {
        fill(7);
        chip.write(GO, SHOW);
        chip.reset();
        assertArrayEquals(new byte[FRAME], chip.front());
        assertTrue(chip.write(GO, WALL) == 0);
    }
}
