package models;

// The kinds of documents a resident can request. The label is what the user sees.
public enum DocumentType {
    BARANGAY_CLEARANCE("Barangay Clearance"),
    CERTIFICATE_OF_INDIGENCY("Certificate of Indigency"),
    CERTIFICATE_OF_RESIDENCY("Certificate of Residency");

    private final String label;

    DocumentType(String label) { this.label = label; }

    // Printing the enum shows the friendly label instead of BARANGAY_CLEARANCE.
    @Override
    public String toString() { return label; }
}
