package application;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import database.ActionResult;
import database.Repository;
import models.DocumentType;
import models.Request;
import models.Staff;
import utilities.ClipboardUtil;
import utilities.Input;
import utilities.Validator;

// The console menus and the flow of the whole program.
public class App {
    private final Repository repo;

    public App(Repository repo) { this.repo = repo; }

    // Main menu loop: keeps running until the user chooses Exit.
    public void run() {
        while (true) {
            System.out.println("\n==========================================");
            System.out.println("   SertifiKap - Barangay Document System");
            System.out.println("==========================================");
            System.out.println("  1. Request Document");
            System.out.println("  2. Check Request Status");
            System.out.println("  3. Admin Log In");
            System.out.println("  0. Exit");
            int choice = Input.choice("Select an option: ");

            switch (choice) {
                case 1: requestDocument(); break;
                case 2: checkStatus(); break;
                case 3: adminLogin(); break;
                case 0:
                    System.out.println("Thank you for using SertifiKap. Goodbye!");
                    return;
                default: System.out.println("Invalid option. Please try again.");
            }
        }
    }

    /* ---------------- B. Request Document ---------------- */

    // Resident flow: choose a document, fill in the details (each one validated), pick a schedule, submit.
    private void requestDocument() {
        System.out.println("\n--- REQUEST DOCUMENT ---");
        DocumentType[] types = DocumentType.values();
        for (int i = 0; i < types.length; i++) {
            System.out.println("  " + (i + 1) + ". " + types[i]);
        }
        System.out.println("  0. Back to Main Menu");
        System.out.println("  You can request more than one document in the same transaction:");
        System.out.println("  type the numbers separated by commas (example: 1,3).");

        // Ask until at least one valid document is chosen and none is chosen twice (0 goes back).
        List<DocumentType> chosen;
        while (true) {
            String answer = Input.line("Select document(s): ");
            if (answer.equals("0")) return;
            chosen = parseDocumentChoices(answer, types);
            if (chosen == null) {
                System.out.println("  Invalid choice. Use the numbers above, separated by commas.");
                continue;
            }
            String problem = Validator.checkDocumentSelection(chosen);
            if (problem == null) break;
            System.out.println("  " + problem);
        }
        System.out.println("\nSelected: " + chosen.size() + " document(s)");
        for (DocumentType t : chosen) System.out.println("  - " + t);
        System.out.println("Please fill in the required information.\n");

        // Each loop below repeats the question until the answer passes validation.
        String name;
        while (true) {
            name = Input.line("Full Name: ");
            if (Validator.isValidName(name)) break;
            System.out.println("  Invalid name. Use letters, spaces, periods, hyphens or apostrophes only.");
        }

        LocalDate birthdate;
        while (true) {
            birthdate = Validator.parseBirthdate(Input.line("Birthdate (YYYY-MM-DD): "));
            if (birthdate != null) break;
            System.out.println("  Invalid birthdate. Use the format YYYY-MM-DD (e.g., 2001-05-24), not a future date.");
        }

        // The age is computed automatically from the birthdate (the resident does not type it).
        int age = Validator.computeAge(birthdate);
        System.out.println("Age (automatic): " + age);

        // Years of residency cannot be more than the resident's age.
        int years;
        while (true) {
            years = Input.choice("Years of Residency in the Barangay: ");
            if (years >= 0 && years <= age) break;
            System.out.println("  Enter a valid number of years (0 up to your age).");
        }

        String contact;
        while (true) {
            contact = Input.line("Contact Number (e.g., 09123456789): ").replaceAll("[\\s-]", "");
            if (Validator.isValidContact(contact)) break;
            System.out.println("  Invalid contact number. It must be 11 digits starting with 09.");
        }

        // Purpose of request: choose from the list; "Other" asks the resident to type it.
        System.out.println("\nPurpose of Request:");
        for (int i = 0; i < Validator.PURPOSES.length; i++) {
            System.out.println("  " + (i + 1) + ". " + Validator.PURPOSES[i]);
        }
        String purpose;
        while (true) {
            int p = Input.choice("Select a purpose: ");
            if (p < 1 || p > Validator.PURPOSES.length) {
                System.out.println("  Invalid choice.");
                continue;
            }
            String selected = Validator.PURPOSES[p - 1];
            String other = "";
            if (Validator.OTHER_PURPOSE.equals(selected)) other = Input.line("Please specify your purpose: ");
            String problem = Validator.checkPurpose(selected, other);
            if (problem == null) {
                purpose = Validator.buildPurpose(selected, other);
                break;
            }
            System.out.println("  " + problem);
        }

        // Pick-up schedule: choose a date, then a time slot.
        List<LocalDate> dates = Validator.availablePickUpDates();
        System.out.println("\nChoose your pick-up date (open every day; holidays are not available):");
        for (int i = 0; i < dates.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + dates.get(i).format(Validator.PICKUP_FMT));
        }
        int dateIdx;
        while (true) {
            dateIdx = Input.choice("Select a pick-up date: ");
            if (dateIdx >= 1 && dateIdx <= dates.size()) break;
            System.out.println("  Invalid choice.");
        }

        System.out.println("\nChoose your pick-up time (7:00 AM to 8:00 PM):");
        for (int i = 0; i < Validator.PICKUP_SLOTS.length; i++) {
            System.out.println("  " + (i + 1) + ". " + Validator.PICKUP_SLOTS[i]);
        }
        int slotIdx;
        while (true) {
            slotIdx = Input.choice("Select a pick-up time: ");
            if (slotIdx >= 1 && slotIdx <= Validator.PICKUP_SLOTS.length) break;
            System.out.println("  Invalid choice.");
        }

        // Save names and purpose in proper capitalization (e.g., "juan dela cruz" -> "Juan Dela Cruz").
        name = Validator.capitalizeWords(name);

        // Stop an accidental double submission of the same request.
        Request duplicate = repo.findActiveDuplicate(name, birthdate, chosen);
        if (duplicate != null) {
            System.out.println("\nYou already have an active request for the same document(s): "
                    + duplicate.getReferenceNumber() + " (" + duplicate.getStatus() + ").");
            System.out.println("Use Check Request Status to follow it. No new request was created.");
            Input.pause();
            return;
        }

        // All answers are valid: save ONE request (one reference number, one queue number)
        // that holds every selected document, and show the receipt.
        Request r = repo.createRequest(name, birthdate, age, "", years, contact, purpose, chosen,
                dates.get(dateIdx - 1), Validator.PICKUP_SLOTS[slotIdx - 1]);
        printReceipt(r);
        Input.pause(); // ENTER goes back to the main menu (the program does not exit)
    }

    // Turns "1,3" into the matching documents. Returns null if something is not a valid number.
    // (A number typed twice is kept twice, so the duplicate check can report it.)
    private List<DocumentType> parseDocumentChoices(String answer, DocumentType[] types) {
        List<DocumentType> result = new ArrayList<>();
        for (String part : answer.split(",")) {
            String t = part.trim();
            if (t.isEmpty()) return null;
            try {
                int n = Integer.parseInt(t);
                if (n < 1 || n > types.length) return null;
                result.add(types[n - 1]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return result;
    }

    // Prints one line per document for receipts and details, with the label on the first line only.
    private void printDocuments(Request r) {
        List<DocumentType> docs = r.getDocumentTypes();
        String label = docs.size() == 1 ? "Document" : "Documents (" + docs.size() + ")";
        for (int i = 0; i < docs.size(); i++) {
            System.out.println(String.format("  %-17s: %s", i == 0 ? label : "", docs.get(i)));
        }
    }

    // Prints a clear receipt with the reference number in a box, so the resident can
    // screenshot it. The number is also copied to the clipboard when possible.
    private void printReceipt(Request r) {
        String ref = r.getReferenceNumber();
        boolean copied = ClipboardUtil.copy(ref);
        String dashes = "--------------------------------------";

        System.out.println("\n==========================================");
        System.out.println("  REQUEST SUBMITTED SUCCESSFULLY");
        System.out.println("==========================================");
        System.out.println("  +" + dashes + "+");
        System.out.println(String.format("  |  %-34s  |", "YOUR REFERENCE NUMBER"));
        System.out.println(String.format("  |  %-34s  |", ref));
        System.out.println("  +" + dashes + "+");
        System.out.println();
        printDocuments(r);
        System.out.println("  Queue Number     : " + r.getQueueLabel());
        System.out.println("  Queue Position   : " + repo.getQueuePosition(r));
        System.out.println("  Total Pending    : " + repo.getTotalPending());
        System.out.println("  Pick-up Schedule : " + r.getPickUpSchedule());
        System.out.println("  Date Submitted   : " + LocalDate.now());
        System.out.println("------------------------------------------");
        System.out.println("  TAKE A SCREENSHOT OF THIS SCREEN, or write down");
        System.out.println("  your reference number. You need it to check your");
        System.out.println("  request status from the main menu.");
        if (copied) {
            System.out.println("\n  Your reference number was copied to the clipboard.");
        } else {
            System.out.println("\n  Tip: select the reference number above and copy it (Ctrl+C).");
        }
    }

    /* ---------------- C. Check Request Status ---------------- */

    // Resident enters name + reference number to see the request's status.
    private void checkStatus() {
        System.out.println("\n--- CHECK REQUEST STATUS ---");
        String name = Input.line("Full Name: ");
        String ref = Input.line("Reference Number: ");

        Request r = repo.findRequest(name, ref);
        if (r == null) {
            System.out.println("\nNo matching request found. Please check your name and reference number.");
            Input.pause();
            return;
        }

        System.out.println("\n------------------------------------------");
        printRequestDetails(r);
        System.out.println("  Queue Number     : " + r.getQueueLabel());
        System.out.println("  Status           : " + r.getStatus());
        switch (r.getStatus()) {
            case PENDING:
                System.out.println("  Queue Position   : " + repo.getQueuePosition(r)
                        + " of " + repo.getTotalPending() + " pending");
                break;
            case UNDER_REVIEW:
                System.out.println("\n  The staff is reviewing your information.");
                break;
            case READY_TO_PICK_UP:
                System.out.println("\n  Approved! Your document is READY TO PICK UP.");
                System.out.println("  Pick-up Schedule : " + r.getPickUpSchedule());
                break;
            case REJECTED:
                System.out.println("  Rejection Reason : " + r.getRejectionReason());
                System.out.println("\n  Please fix the problem above and submit a new request.");
                break;
            case COMPLETED:
                System.out.println("\n  Your document has already been released. Thank you!");
                break;
        }
        System.out.println("------------------------------------------");
        Input.pause();
    }

    // Prints all the resident's details of one request (used by status check and dashboard).
    private void printRequestDetails(Request r) {
        System.out.println("  Reference Number : " + r.getReferenceNumber());
        printDocuments(r);
        System.out.println("  Full Name        : " + r.getFullName());
        System.out.println("  Birthdate        : " + r.getBirthdate());
        System.out.println("  Age              : " + r.getAge());
        System.out.println("  Years of Residency: " + r.getYearsOfResidency());
        System.out.println("  Contact Number   : " + r.getContactNumber());
        System.out.println("  Purpose          : " + r.getPurpose());
        System.out.println("  Pick-up Schedule : " + r.getPickUpSchedule());
    }

    /* ---------------- D. Admin Log In (authorized personnel only) ---------------- */

    // Staff log in with up to 3 attempts. There is no sign up: only the accounts in
    // Repository.AUTHORIZED_STAFF can enter.
    private void adminLogin() {
        System.out.println("\n--- ADMIN LOG IN (Authorized personnel only) ---");
        for (int attempts = 1; attempts <= 3; attempts++) {
            String username = Input.line("Username (or 0 to go back): ");
            if (username.equals("0")) return;
            String password = Input.password("Password: ");
            Staff s = repo.authenticate(username, password);
            if (s != null) {
                System.out.println("\nWelcome, " + s.getUsername() + "!");
                dashboard(s);
                return;
            }
            System.out.println("  Incorrect username or password. Attempt " + attempts + " of 3.");
        }
        System.out.println("Too many failed attempts. Returning to the main menu.");
    }

    /* ---------------- Dashboard & E. Request Processing ---------------- */

    // Staff dashboard. Flow: Mark Under Review -> read the information -> Approve or Reject.
    private void dashboard(Staff staff) {
        while (true) {
            Request review = repo.getCurrentUnderReview();
            List<Request> pending = repo.getPendingQueue();
            List<Request> active = repo.getActiveQueue();

            System.out.println("\n==========================================");
            System.out.println("   REQUEST QUEUE (FIRST COME, FIRST SERVED)");
            System.out.println("==========================================");

            if (active.isEmpty()) {
                System.out.println("  No Pending Requests.");
            } else {
                System.out.printf("  %-8s %-20s %-46s %-5s %-16s %-14s%n", "Queue", "Reference", "Document(s)", "Qty", "Name", "Status");
                for (int i = 0; i < active.size(); i++) {
                    Request r = active.get(i);
                    String marker = (i == 0) ? "> " : "  "; // '>' marks the request handled first
                    System.out.printf("%s%-8s %-20s %-46s %-5d %-16s %-14s%n", marker, r.getQueueLabel(),
                            r.getReferenceNumber(), r.getDocumentsLabel(), r.getDocumentCount(),
                            r.getFullName(), r.getStatus());
                }
            }

            if (review != null) {
                // The admin is reading this request: show everything, then Approve / Reject.
                System.out.println("\n  UNDER REVIEW - read the information, then Approve or Reject:");
                printRequestDetails(review);
                System.out.println("\n  1. Approve");
                System.out.println("  2. Reject");
                System.out.println("  3. Log Out");
                int choice = Input.choice("Select an option: ");
                if (choice == 1) approve(review, staff);
                else if (choice == 2) reject(review, staff);
                else if (choice == 3) {
                    System.out.println("Logged out. Goodbye, " + staff.getUsername() + "!");
                    return;
                } else System.out.println("Invalid option.");
            } else {
                if (!pending.isEmpty()) {
                    Request next = pending.get(0);
                    System.out.println("\n  Next in line: " + next.getQueueLabel() + " | "
                            + next.getReferenceNumber() + " | " + next.getFullName());
                }
                System.out.println("\n  1. Mark Under Review");
                System.out.println("  2. Log Out");
                int choice = Input.choice("Select an option: ");
                if (choice == 1) markUnderReview(pending, staff);
                else if (choice == 2) {
                    System.out.println("Logged out. Goodbye, " + staff.getUsername() + "!");
                    return;
                } else System.out.println("Invalid option.");
            }
        }
    }

    // Takes the earliest pending request (first come, first served) and marks it Under Review.
    // The checks (authorized admin, first in line, only one at a time) are done by the Repository.
    private void markUnderReview(List<Request> pending, Staff staff) {
        if (pending.isEmpty()) {
            System.out.println("No Pending Requests.");
            return;
        }
        ActionResult result = repo.startReview(pending.get(0), staff);
        System.out.println("\n" + (result.isSuccess() ? "" : "ERROR: ") + result.getMessage());
    }

    // Approve: asks for confirmation first. The Repository refuses requests that are already
    // approved / rejected / completed or have missing information, and tells us why.
    private void approve(Request r, Staff staff) {
        if (!Input.yesNo("Are you sure you want to approve request " + r.getReferenceNumber()
                + " of " + r.getFullName() + "?")) {
            System.out.println("Approval cancelled.");
            return;
        }
        ActionResult result = repo.approveRequest(r, staff);
        System.out.println("\n" + (result.isSuccess() ? "" : "ERROR: ") + result.getMessage());
        if (result.isSuccess()) System.out.println("The resident can see this in Check Request Status.");
    }

    // Reject: asks for confirmation and a required reason (not empty, not only spaces)
    // that the resident will see.
    private void reject(Request r, Staff staff) {
        if (!Input.yesNo("Are you sure you want to reject request " + r.getReferenceNumber()
                + " of " + r.getFullName() + "?")) {
            System.out.println("Rejection cancelled.");
            return;
        }
        String reason;
        while (true) {
            reason = Input.line("Reason for rejection (the resident will see this): ");
            String problem = Validator.checkRejectionReason(reason);
            if (problem == null) break;
            System.out.println("  " + problem);
        }
        ActionResult result = repo.rejectRequest(r, reason, staff);
        System.out.println("\n" + (result.isSuccess() ? "" : "ERROR: ") + result.getMessage());
    }
}
