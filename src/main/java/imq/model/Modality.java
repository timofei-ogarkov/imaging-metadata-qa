package imq.model;

/** Allowed imaging modalities (REQ-03). */
public enum Modality {
    CT, MR, PET, XR;

    /** Returns true when {@code value} is exactly the name of a modality (case-sensitive). */
    public static boolean isValid(String value) {
        for (Modality m : values()) {
            if (m.name().equals(value)) {
                return true;
            }
        }
        return false;
    }
}
