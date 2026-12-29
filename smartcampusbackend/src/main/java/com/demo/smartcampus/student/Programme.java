package com.demo.smartcampus.student;

/** Programmes of ENSA Khouribga, with their number of years. */
public enum Programme {
    API(2),
    GI(3),
    IID(3),
    MGSI(3),
    IRIC(3),
    GE(3),
    GPEE(3),
    IMSD(2),
    /** Doctorate: year 4 means the fourth year or later. */
    STI(4);

    private final int years;

    Programme(int years) {
        this.years = years;
    }

    public int years() {
        return years;
    }

    public boolean hasYear(int year) {
        return year >= 1 && year <= years;
    }

    /** True for the normal next step: the following year, or the engineering cycle after API2. */
    public boolean isNextStep(int year, Programme next, int nextYear) {
        return next == this ? nextYear == year + 1 : this == API && year == API.years && next.isEngineering() && nextYear == 1;
    }

    private boolean isEngineering() {
        return this != API && this != IMSD && this != STI;
    }
}
