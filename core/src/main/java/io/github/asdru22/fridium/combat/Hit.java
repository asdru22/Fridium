package io.github.asdru22.fridium.combat;

public record Hit(double amount, boolean crit, Kind hitKind) {
    public enum Kind {
        MELEE, RANGED, MAGIC
    }

}
