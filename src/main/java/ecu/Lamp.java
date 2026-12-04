package ecu;

/** Lamp loads of the simulated lighting ECU. DIDs are invented and illustrative. */
public enum Lamp {
    HB(0),   // high beam
    LB(1),   // low beam
    DRL(2),  // daytime running light
    PL(3),   // position light
    TI(4),   // turn indicator
    SRP(5),  // stop / rear position
    CL(6);   // corner light

    private final int index;

    Lamp(int index) {
        this.index = index;
    }

    public int statusDid() {
        return 0x2001 + index;
    }

    public int ioControlDid() {
        return 0x3001 + index;
    }
}
