package models;

// The stages a request goes through, from submission to pick up (or rejection).
public enum Status {
    PENDING("Pending"),
    UNDER_REVIEW("Under Review"),
    READY_TO_PICK_UP("Ready to Pick Up"),
    REJECTED("Rejected"),
    // NEW: final state for a request whose document was already handed over.
    // (Nothing in the UI sets it yet; it exists so approve/reject can safely refuse such requests.)
    COMPLETED("Completed");

    private final String label;

    Status(String label) { this.label = label; }

    @Override
    public String toString() { return label; }
}
