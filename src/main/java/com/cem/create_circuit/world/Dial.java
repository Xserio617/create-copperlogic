package com.cem.create_circuit.world;

import java.util.List;

public interface Dial {

    int dial();

    int dials();

    String dialText(int position);

    void setDial(int position, int range);

    default int range() {
        return 0;
    }

    default List<String> ranges() {
        return List.of();
    }
}
