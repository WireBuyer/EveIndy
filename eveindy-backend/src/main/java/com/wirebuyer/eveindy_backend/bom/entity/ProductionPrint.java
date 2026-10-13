package com.wirebuyer.eveindy_backend.bom.entity;

/**
 * Production settings for a blueprint, including print count, optional run count,
 * and material and time efficiency levels.
 *
 * @param blueprintID the blueprint id
 * @param prints the number of prints; must be positive
 * @param runs the requested run count; positive for roots, {@code null} for children
 * @param me the material efficiency level; must be in the range 0 to 10 inclusive
 * @param te the time efficiency level; must be in the range 0 to 20 inclusive and is rounded
 *           down to an even value
 */
public record ProductionPrint(int blueprintID, int prints, Integer runs, int me, int te) {

    /**
     * Validates print and run counts and efficiency bounds, then rounds time
     * efficiency down to an even value.
     *
     * @throws IllegalArgumentException if {@code prints} is less than 1, or
     *                                  {@code runs} is non-null and less than 1,
     *                                  {@code me} is outside 0 to 10, or
     *                                  {@code te} is outside 0 to 20
     */
    public ProductionPrint {
        if (prints < 1) {
            throw new IllegalArgumentException("Requested prints must be positive");
        }
        if (runs != null && runs < 1) {
            throw new IllegalArgumentException("Requested runs must be positive");
        }
        if (me < 0 || me > 10) {
            throw new IllegalArgumentException("Material efficiency must be between 0 and 10 inclusive");
        }
        if (te < 0 || te > 20 || te % 2 != 0) {
            throw new IllegalArgumentException("Time efficiency must be even and between 0 and 20 inclusive");
        }
    }
}
