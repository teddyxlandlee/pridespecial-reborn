package ygp.pridespecial;

/// Serial proxy for [BlankFlagShapeFactory] and [SingleColorFlagShapeFactory].
record SimpleSerProxy(boolean isBlank, int color) implements java.io.Serializable {
    @java.io.Serial
    private static final long serialVersionUID = 1L;

    @SuppressWarnings("unused")
    static SimpleSerProxy ofBlank() {
        return new SimpleSerProxy(true, -1);
    }

    static SimpleSerProxy ofSingle(int color) {
        return new SimpleSerProxy(false, color);
    }

    @SuppressWarnings("unused")
    static SimpleSerProxy ofSingle(Object shape) throws ClassCastException {
        return ofSingle(SingleColorFlagShapeFactory.serialGetColor(shape));
    }

    @java.io.Serial
    private Object readResolve() {
        if (isBlank) {
            return BlankFlagShapeFactory.getInstance();
        } else {
            return SingleColorFlagShapeFactory.newFlag(color);
        }
    }
}
