package models;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import utilities.Validator;

// One document request. Serializable so it can be saved to the .dat file.
public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    // Resident's details are final: they cannot change after submission.
    private final String referenceNumber;
    private final int queueNumber;
    // The day this request was submitted. The queue number restarts every day, so this is what
    // tells "Q1 of Dec 1" and "Q1 of Dec 2" apart. (null in records saved by older versions;
    // getRequestDate() then reads the day from the reference number instead.)
    private final LocalDate requestDate;
    private final String fullName;
    private final LocalDate birthdate;
    private final int age;
    private final String address;
    private final int yearsOfResidency;
    private final String contactNumber;
    private final String purpose;
    // The FIRST requested document. Kept so records saved before multi-document requests existed
    // still load; use getDocumentTypes() to get everything that was requested.
    private final DocumentType documentType;
    // NEW: every document requested in this ONE transaction (null in records saved by older versions).
    private final List<DocumentType> documentTypes;
    // The pick-up schedule chosen by the resident (null in records saved by older versions).
    private final LocalDate pickUpDate;
    private final String pickUpSlot;
    // Status and rejection reason are the only fields staff can change.
    private Status status;
    private String rejectionReason;

    // One document (kept so older code and tests that request a single document still work).
    public Request(String referenceNumber, int queueNumber, LocalDate requestDate, String fullName,
                   LocalDate birthdate, int age, String address, int yearsOfResidency,
                   String contactNumber, String purpose, DocumentType documentType,
                   LocalDate pickUpDate, String pickUpSlot) {
        this(referenceNumber, queueNumber, requestDate, fullName, birthdate, age, address,
                yearsOfResidency, contactNumber, purpose,
                documentType == null ? new ArrayList<DocumentType>() : Collections.singletonList(documentType),
                pickUpDate, pickUpSlot);
    }

    // One transaction with one or more documents: ONE reference number and ONE queue number.
    public Request(String referenceNumber, int queueNumber, LocalDate requestDate, String fullName,
                   LocalDate birthdate, int age, String address, int yearsOfResidency,
                   String contactNumber, String purpose, List<DocumentType> documentTypes,
                   LocalDate pickUpDate, String pickUpSlot) {
        this.referenceNumber = referenceNumber;
        this.queueNumber = queueNumber;
        this.requestDate = requestDate;
        this.fullName = fullName;
        this.birthdate = birthdate;
        this.age = age;
        this.address = address;
        this.yearsOfResidency = yearsOfResidency;
        this.contactNumber = contactNumber;
        this.purpose = purpose;
        this.documentTypes = documentTypes == null ? new ArrayList<DocumentType>() : new ArrayList<>(documentTypes);
        this.documentType = this.documentTypes.isEmpty() ? null : this.documentTypes.get(0);
        this.pickUpDate = pickUpDate;
        this.pickUpSlot = pickUpSlot;
        this.status = Status.PENDING; // every new request starts as Pending
    }

    // Getters: read-only access to the private fields above.
    public String getReferenceNumber() { return referenceNumber; }
    public int getQueueNumber() { return queueNumber; }
    public String getFullName() { return fullName; }
    public LocalDate getBirthdate() { return birthdate; }
    public int getAge() { return age; }
    public String getAddress() { return address; }
    public int getYearsOfResidency() { return yearsOfResidency; }
    public String getContactNumber() { return contactNumber; }
    public String getPurpose() { return purpose; }
    // The first requested document (see getDocumentTypes() for all of them).
    public DocumentType getDocumentType() {
        List<DocumentType> all = getDocumentTypes();
        return all.isEmpty() ? null : all.get(0);
    }

    // NEW: ALL documents of this transaction. Works for old single-document records too.
    public List<DocumentType> getDocumentTypes() {
        if (documentTypes != null && !documentTypes.isEmpty()) return Collections.unmodifiableList(documentTypes);
        if (documentType != null) return Collections.singletonList(documentType);
        return Collections.emptyList();
    }

    // NEW: how many documents are in this transaction.
    public int getDocumentCount() { return getDocumentTypes().size(); }

    // NEW: all documents on one line, e.g. "Barangay Clearance, Certificate of Residency".
    public String getDocumentsLabel() {
        StringBuilder sb = new StringBuilder();
        for (DocumentType t : getDocumentTypes()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t);
        }
        return sb.toString();
    }
    public LocalDate getPickUpDate() { return pickUpDate; }
    public String getPickUpSlot() { return pickUpSlot; }
    public Status getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }

    // The day this request was submitted (= the day its queue number belongs to). Old records
    // have no saved day, so it is read from the reference number (BRGY-yyyyMMdd-0001).
    // Returns null if it cannot be worked out.
    public LocalDate getRequestDate() {
        if (requestDate != null) return requestDate;
        try {
            String[] parts = referenceNumber.split("-");
            return LocalDate.parse(parts[1], DateTimeFormatter.BASIC_ISO_DATE);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Same as getRequestDate() (the earlier name of this method).
    public LocalDate getQueueDate() { return getRequestDate(); }

    // Formats the queue number as Q1, Q2, ... (it starts again at Q1 every new day).
    public String getQueueLabel() { return "Q" + queueNumber; }

    // The pick-up schedule as one line, e.g. "Tue, Dec 1, 2026, 9:00 AM - 10:00 AM".
    public String getPickUpSchedule() {
        if (pickUpDate == null) return "Not set";
        return pickUpDate.format(Validator.PICKUP_FMT) + ", " + pickUpSlot;
    }

    /* ---------- NEW: rules about what the staff may do with this request ---------- */

    // Only a request that is being reviewed can be approved (it must be read first).
    public boolean canBeApproved() { return status == Status.UNDER_REVIEW; }

    // A request can be rejected until it is approved, rejected or completed.
    public boolean canBeRejected() { return status == Status.PENDING || status == Status.UNDER_REVIEW; }

    // Lists the required information that is missing or invalid (empty list = all complete).
    // Approval is refused while this list is not empty.
    public List<String> getMissingInformation() {
        List<String> missing = new ArrayList<>();
        if (referenceNumber == null || referenceNumber.trim().isEmpty()) missing.add("reference number");
        if (fullName == null || !Validator.isValidName(fullName)) missing.add("full name");
        if (birthdate == null) missing.add("birthdate");
        if (age < 0 || age > 120) missing.add("age");
        if (yearsOfResidency < 0 || yearsOfResidency > age) missing.add("years of residency");
        if (contactNumber == null || !Validator.isValidContact(contactNumber)) missing.add("contact number");
        if (purpose == null || purpose.trim().isEmpty()) missing.add("purpose of request");
        List<DocumentType> docs = getDocumentTypes();
        if (docs.isEmpty()) missing.add("document type");
        else if (new HashSet<>(docs).size() != docs.size()) missing.add("document list (a document is listed twice)");
        if (pickUpDate == null) missing.add("pick-up date");
        if (pickUpSlot == null || pickUpSlot.trim().isEmpty()) missing.add("pick-up time");
        return missing;
    }

    /* ---------- Status changes done by the staff (each one is guarded) ---------- */

    // Pending -> Under Review.
    public void markUnderReview() {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Only a Pending request can be marked Under Review (now: " + status + ").");
        }
        this.status = Status.UNDER_REVIEW;
    }

    // Under Review -> Ready to Pick Up.
    public void markReadyToPickUp() {
        if (!canBeApproved()) {
            throw new IllegalStateException("Only a request that is Under Review can be approved (now: " + status + ").");
        }
        this.status = Status.READY_TO_PICK_UP;
    }

    // Pending / Under Review -> Rejected, with a required reason the resident can read later.
    public void reject(String reason) {
        if (!canBeRejected()) {
            throw new IllegalStateException("This request can no longer be rejected (now: " + status + ").");
        }
        String problem = Validator.checkRejectionReason(reason);
        if (problem != null) throw new IllegalArgumentException(problem);
        this.status = Status.REJECTED;
        this.rejectionReason = reason.trim();
    }

    // Puts the status back the way it was. Used only when saving to the file failed, so the
    // screen never shows a change that was not really stored.
    public void rollbackTo(Status previousStatus, String previousReason) {
        this.status = previousStatus;
        this.rejectionReason = previousReason;
    }
}
