package com.cem.create_circuit.logic;

/** Programs for the vehicles of Create: Aeronautics. The handbook shows them, and the airship tests drive with them. */
public final class Autopilots {

    private static final String GOAL = "go 120, 80, -300";

    /** 0 and 1 stop the engine on the left and on the right, 2 is the strength of the burner. The burner is slow to act, so aim is the height in six seconds. */
    public static final String AIRSHIP = GOAL + """

            old = 100
            forever
              h = 100 + above - below
              aim = h + (h - old) * 6
              old = h

              lift = 2
              if aim > 101
                lift = 3
              end
              if aim < 99
                lift = 1
              end
              if above > 40
                lift = 5
              end
              if below > 40
                lift = 0
              end
              output 2 = lift

              near = distance < 6
              output 0 = left > 8 or near
              output 1 = right > 8 or near
              wait 1 second
            end
            """;

    /** 0 and 1 stop the wheels on the left and on the right. */
    public static final String CAR = GOAL + """

            forever
              near = distance < 6
              if distance < 16 and speed > 3
                near = 1
              end

              output 0 = left > 10 or near
              output 1 = right > 10 or near
              wait
            end
            """;

    /** 0 and 1 stop the propeller on the left and on the right. */
    public static final String PLANE = GOAL + """

            forever
              a = left > 8
              b = right > 8

              if lean_left > 15
                a = 0
                b = 1
              end
              if lean_right > 15
                a = 1
                b = 0
              end

              if nose_up > 20
                a = 1
                b = 1
              end
              output 0 = a
              output 1 = b
              wait
            end
            """;

    private Autopilots() {
    }

    public static String to(String program, int x, int y, int z) {
        return program.replace(GOAL, "go " + x + ", " + y + ", " + z);
    }
}
