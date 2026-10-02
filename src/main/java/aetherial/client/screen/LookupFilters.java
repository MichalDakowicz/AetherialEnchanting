package aetherial.client.screen;

/** Independent catalogue facets. Registry and tag facts are supplied by the screen. */
final class LookupFilters {
    enum Category { ALL, STANDARD, AETHERIAL }
    enum Carrier { ALL, BOOK, RUNE }
    enum Access { ALL, ORDINARY, ALTAR_ONLY }
    enum Origin { ALL, AETHERIAL, MINECRAFT, OTHER }

    private LookupFilters() {}

    static <T extends Enum<T>> T next(T value) {
        T[] values = value.getDeclaringClass().getEnumConstants();
        return values[(value.ordinal() + 1) % values.length];
    }

    static boolean matches(Category category, Carrier carrier, Access access, Origin origin,
                           String namespace, boolean aetherial, boolean rune, boolean ordinary) {
        return (category == Category.ALL || (category == Category.AETHERIAL) == aetherial)
            && (carrier == Carrier.ALL || (carrier == Carrier.RUNE) == rune)
            && (access == Access.ALL || (access == Access.ORDINARY) == ordinary)
            && (origin == Origin.ALL || switch (origin) {
                case AETHERIAL -> namespace.equals("aetherial");
                case MINECRAFT -> namespace.equals("minecraft");
                case OTHER -> !namespace.equals("aetherial") && !namespace.equals("minecraft");
                case ALL -> true;
            });
    }
}
