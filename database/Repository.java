package database;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import models.DocumentType;
import models.Request;
import models.Staff;
import models.Status;
import utilities.Validator;

// Handles saving/loading the Database and all searching of requests and staff.
public class Repository {
    /**
     * AUTHORIZED PERSONNEL: the ONLY accounts that can log in as admin.
     * There is no sign up anymore. To add, remove or change an account, edit this list
     * ({username, password}) and run the program again. The list is applied every time the
     * program starts: accounts that are not listed here are removed from the saved data.
     * CHANGE THE DEFAULT PASSWORD BEFORE USING THE SYSTEM.
     */
    private static final String[][] AUTHORIZED_STAFF = {
            {"trescuties", "trescutiespassword"}
    };

    // NEW: oldest first = first come, first served. Requests are ordered by the day they were
    // made and then by their queue number, because the queue number restarts every day.
    private static final Comparator<Request> QUEUE_ORDER =
            Comparator.comparing(Request::getRequestDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder()))
                    .thenComparingInt(Request::getQueueNumber);

    private final String filePath;
    // NEW: where "today" comes from. The program uses the system date; tests can pass their own.
    private final Supplier<LocalDate> today;
    private Database db;
    // NEW: true when an existing data file could neither be read nor backed up. Saving is then
    // switched off for the whole session, so the unreadable file can never be overwritten.
    private boolean saveBlocked = false;

    public Repository(String filePath) {
        this(filePath, LocalDate::now);
    }

    public Repository(String filePath, Supplier<LocalDate> today) {
        this.filePath = filePath;
        this.today = today;
        // Stop early if two authorized accounts share the same username (case-insensitive).
        Set<String> seen = new HashSet<>();
        for (String[] account : AUTHORIZED_STAFF) {
            if (!seen.add(account[0].toLowerCase())) {
                throw new IllegalStateException("Duplicate staff username: " + account[0]);
            }
        }
        boolean upgraded = load();
        syncAuthorizedStaff();
        if (upgraded) save(); // store the file in the new layout (a backup of the old one was kept)
    }

    // Reads the saved data file. Returns true when an older file was read and should be re-saved
    // in the current layout.
    //  - Files from the single-file version (classes in the default package) are migrated.
    //  - Before an older file is upgraded, a backup copy of it is kept.
    //  - If the file cannot be read at all, it is NEVER silently replaced: a backup copy is made
    //    first, and if even that is impossible, saving is switched off for this session.
    private boolean load() {
        File file = new File(filePath);
        if (!file.exists()) {
            db = new Database();
            return false;
        }
        try (InputStream raw = new BufferedInputStream(new FileInputStream(file));
             ObjectInputStream in = new MigratingObjectInputStream(raw)) {
            Object loaded = in.readObject();
            if (!(loaded instanceof Database)) {
                throw new InvalidClassException("This is not a SertifiKAP data file.");
            }
            db = (Database) loaded;
            if (db.requests == null || db.staffList == null) {
                throw new InvalidClassException("The data file is incomplete.");
            }
            if (db.dataVersion < Database.CURRENT_VERSION) {
                File backup = makeBackup(file, "before-update");
                if (backup == null) {
                    // Could not keep a copy of the old file: use the data but do not overwrite the file.
                    saveBlocked = true;
                    System.out.println("Warning: could not back up the old data file, so changes will NOT be saved "
                            + "this session. Check that the folder is writable.");
                    return false;
                }
                System.out.println("Your saved data was upgraded. A copy of the original was kept as: " + backup.getName());
                db.dataVersion = Database.CURRENT_VERSION;
                return true;
            }
            return false;
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            String reason = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            File backup = makeBackup(file, "unreadable");
            if (backup != null) {
                System.out.println("Warning: could not read the saved data (" + reason + "). "
                        + "The file was kept as " + backup.getName() + " and the system is starting empty.");
            } else {
                saveBlocked = true;
                System.out.println("Warning: could not read the saved data (" + reason + ") and could not copy it. "
                        + "Changes will NOT be saved this session so the file is not overwritten.");
            }
            db = new Database();
            return false;
        }
    }

    // Copies the data file to "<file>.<tag>-<date>-<time>.bak" and returns the copy (null if it failed).
    private File makeBackup(File original, String tag) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        File copy = new File(original.getPath() + "." + tag + "-" + stamp + ".bak");
        int n = 1;
        while (copy.exists()) {
            copy = new File(original.getPath() + "." + tag + "-" + stamp + "-" + (n++) + ".bak");
        }
        try {
            Files.copy(original.toPath(), copy.toPath());
            return copy;
        } catch (IOException e) {
            return null;
        }
    }

    // Reads data files written by the single-file version of SertifiKAP, where Request, Staff,
    // Database, Status and DocumentType had no package. Java matches classes by simple name when
    // a class moves to another package, so redirecting the names is all that is needed.
    private static class MigratingObjectInputStream extends ObjectInputStream {
        private static final Map<String, String> OLD_NAMES = new HashMap<>();
        static {
            OLD_NAMES.put("Request", "models.Request");
            OLD_NAMES.put("Staff", "models.Staff");
            OLD_NAMES.put("Status", "models.Status");
            OLD_NAMES.put("DocumentType", "models.DocumentType");
            OLD_NAMES.put("Database", "database.Database");
        }

        MigratingObjectInputStream(InputStream in) throws IOException { super(in); }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
            String newName = OLD_NAMES.get(desc.getName());
            if (newName != null) return Class.forName(newName);
            return super.resolveClass(desc);
        }
    }

    // Makes the saved staff accounts match the AUTHORIZED_STAFF list above.
    private void syncAuthorizedStaff() {
        // 1) Remove anyone who is not on the authorized list (for example old sign-up accounts).
        boolean changed = db.staffList.removeIf(s -> Arrays.stream(AUTHORIZED_STAFF)
                .noneMatch(a -> a[0].equalsIgnoreCase(s.getUsername())));

        // 2) Add missing authorized accounts, or refresh them if the password in the list changed.
        for (String[] account : AUTHORIZED_STAFF) {
            Staff existing = null;
            for (Staff s : db.staffList) {
                if (s.getUsername().equalsIgnoreCase(account[0])) existing = s;
            }
            if (existing == null || !existing.checkPassword(account[1])) {
                if (existing != null) db.staffList.remove(existing);
                db.staffList.add(new Staff(account[0], account[1]));
                changed = true;
            }
        }
        if (changed) save();
    }

    // Writes the whole database to the file. Called after every change.
    // It writes to a temporary file first and then swaps it in, so a crash while saving can never
    // leave a half-written data file. Returns true when saved (false lets the caller undo its change).
    private boolean save() {
        if (saveBlocked) {
            System.out.println("Warning: saving is switched off this session (the existing data file could not be read or backed up).");
            return false;
        }
        File target = new File(filePath);
        File temp = new File(filePath + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
            out.writeObject(db);
        } catch (IOException e) {
            System.out.println("Warning: could not save data (" + e.getMessage() + ")");
            temp.delete();
            return false;
        }
        try {
            try {
                Files.move(temp.toPath(), target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            System.out.println("Warning: could not save data (" + e.getMessage() + ")");
            temp.delete();
            return false;
        }
    }

    /* ---------- Requests ---------- */

    // Creates a new request for ONE document (same as before; see the list version below).
    public Request createRequest(String fullName, LocalDate birthdate, int age, String address,
                                 int yearsOfResidency, String contactNumber, String purpose,
                                 DocumentType type, LocalDate pickUpDate, String pickUpSlot) {
        return createRequest(fullName, birthdate, age, address, yearsOfResidency, contactNumber,
                purpose, Collections.singletonList(type), pickUpDate, pickUpSlot);
    }

    // Creates ONE transaction for one or more documents: ONE reference number and ONE queue
    // number for the whole list. Throws IllegalArgumentException if no document is given or
    // the same document is listed twice (the screens check this first and show a message).
    public Request createRequest(String fullName, LocalDate birthdate, int age, String address,
                                 int yearsOfResidency, String contactNumber, String purpose,
                                 List<DocumentType> types, LocalDate pickUpDate, String pickUpSlot) {
        String selectionProblem = Validator.checkDocumentSelection(types);
        if (selectionProblem != null) throw new IllegalArgumentException(selectionProblem);
        List<DocumentType> documents = new ArrayList<>(types);
        Collections.sort(documents); // always in the same order: the order of the document list

        LocalDate day = today.get();

        // NEW - daily queue reset. The next queue number is "the highest number already given
        // today, plus 1". A new day has no requests yet, so it starts again at 1. Closing and
        // reopening the program the same day continues the count, and older days keep their numbers.
        int queueNo = nextQueueNumber(day);

        // Reference numbers keep counting forever, so each one is unique. The extra check
        // guarantees it even if a saved file has an out-of-date counter.
        db.requestCounter++;
        String ref = buildReference(day);
        while (referenceExists(ref)) {
            db.requestCounter++;
            ref = buildReference(day);
        }

        db.queueCounter = queueNo;
        db.queueCounterDate = day;
        Request r = new Request(ref, queueNo, day, fullName, birthdate, age, address,
                yearsOfResidency, contactNumber, purpose, documents, pickUpDate, pickUpSlot);
        db.requests.add(r);
        save();
        return r;
    }

    // Highest queue number given on that day + 1 (1 when nobody has a number for that day yet).
    private int nextQueueNumber(LocalDate day) {
        int highest = 0;
        for (Request r : db.requests) {
            if (day.equals(r.getRequestDate()) && r.getQueueNumber() > highest) {
                highest = r.getQueueNumber();
            }
        }
        return highest + 1;
    }

    // Reference number format: BRGY-<date>-<running number>, e.g. BRGY-20261130-0001
    private String buildReference(LocalDate day) {
        return String.format("BRGY-%s-%04d", day.format(DateTimeFormatter.BASIC_ISO_DATE), db.requestCounter);
    }

    private boolean referenceExists(String ref) {
        for (Request r : db.requests) {
            if (r.getReferenceNumber().equalsIgnoreCase(ref)) return true;
        }
        return false;
    }

    // Finds a request by name AND reference number (both must match, case-insensitive).
    public Request findRequest(String name, String referenceNumber) {
        for (Request r : db.requests) {
            if (r.getReferenceNumber().equalsIgnoreCase(referenceNumber.trim())
                    && r.getFullName().equalsIgnoreCase(name.trim())) {
                return r;
            }
        }
        return null;
    }

    // NEW: looks for an active (Pending / Under Review) request of the same person for exactly the
    // same documents. Used to stop an accidental double submission. Returns null if there is none.
    public Request findActiveDuplicate(String name, LocalDate birthdate, List<DocumentType> documents) {
        if (name == null || birthdate == null || documents == null) return null;
        Set<DocumentType> wanted = new HashSet<>(documents);
        for (Request r : db.requests) {
            boolean active = r.getStatus() == Status.PENDING || r.getStatus() == Status.UNDER_REVIEW;
            if (active && r.getFullName().equalsIgnoreCase(name.trim())
                    && birthdate.equals(r.getBirthdate())
                    && new HashSet<>(r.getDocumentTypes()).equals(wanted)) {
                return r;
            }
        }
        return null;
    }

    /** Pending requests sorted oldest first (First Come, First Served). */
    public List<Request> getPendingQueue() {
        return db.requests.stream()
                .filter(r -> r.getStatus() == Status.PENDING)
                .sorted(QUEUE_ORDER)
                .collect(Collectors.toList());
    }

    // Requests the admin is currently reading (Under Review).
    public List<Request> getUnderReview() {
        return db.requests.stream()
                .filter(r -> r.getStatus() == Status.UNDER_REVIEW)
                .sorted(QUEUE_ORDER)
                .collect(Collectors.toList());
    }

    // The request the admin is reviewing right now, or null if there is none.
    public Request getCurrentUnderReview() {
        List<Request> list = getUnderReview();
        return list.isEmpty() ? null : list.get(0);
    }

    // Everything still waiting for the admin (Under Review + Pending), earliest first.
    public List<Request> getActiveQueue() {
        return db.requests.stream()
                .filter(r -> r.getStatus() == Status.PENDING || r.getStatus() == Status.UNDER_REVIEW)
                .sorted(QUEUE_ORDER)
                .collect(Collectors.toList());
    }

    // The place of a request in the pending line (1 = next to be processed, 0 = not pending).
    public int getQueuePosition(Request request) {
        List<Request> pending = getPendingQueue();
        int index = pending.indexOf(request);
        return index == -1 ? 0 : index + 1;
    }

    public int getTotalPending() { return getPendingQueue().size(); }

    // Saves after the staff changed a request's status.
    public void update() { save(); }

    /* ---------- NEW: validated admin actions ----------
     * Every action returns an ActionResult (success or a clear error message) and changes
     * nothing when it fails. The checks, in order: is the admin authorized, does the request
     * exist, is the status change allowed, is the information complete, can it be saved.
     * If saving to the file fails, the change is undone so the screen never lies.
     */

    // True only for a staff account that is still on the authorized list.
    // (Compares the exact account object that authenticate() gave out, so a made-up Staff fails.)
    public boolean isAuthorized(Staff staff) {
        return staff != null && db.staffList.contains(staff);
    }

    // Checks that apply to every admin action. Returns null when everything is fine.
    private String checkCommon(Request r, Staff staff) {
        if (!isAuthorized(staff)) return "Not allowed: only an authorized admin who is logged in can do this.";
        if (r == null || !db.requests.contains(r)) return "That request could not be found.";
        return null;
    }

    // Pending -> Under Review. Only the first request in line, and only one at a time.
    public ActionResult startReview(Request r, Staff staff) {
        try {
            String problem = checkCommon(r, staff);
            if (problem != null) return ActionResult.fail(problem);
            if (r.getStatus() != Status.PENDING) {
                return ActionResult.fail("Request " + r.getReferenceNumber() + " is already "
                        + r.getStatus() + " and cannot be marked Under Review.");
            }
            Request current = getCurrentUnderReview();
            if (current != null) {
                return ActionResult.fail("Please Approve or Reject the request that is currently Under Review first ("
                        + current.getReferenceNumber() + ").");
            }
            List<Request> pending = getPendingQueue();
            if (pending.isEmpty() || pending.get(0) != r) {
                return ActionResult.fail("Requests are handled first come, first served. "
                        + "Please review the request that is first in line.");
            }

            Status previous = r.getStatus();
            String previousReason = r.getRejectionReason();
            r.markUnderReview();
            if (!save()) {
                r.rollbackTo(previous, previousReason);
                return ActionResult.fail("The change could not be saved to the data file. Nothing was changed.");
            }
            return ActionResult.ok(r.getQueueLabel() + " (" + r.getReferenceNumber()
                    + ") is now UNDER REVIEW. Read the information, then Approve or Reject.");
        } catch (RuntimeException e) {
            return ActionResult.fail("Unexpected error: " + e.getMessage());
        }
    }

    // Under Review -> Ready to Pick Up.
    public ActionResult approveRequest(Request r, Staff staff) {
        try {
            String problem = checkCommon(r, staff);
            if (problem != null) return ActionResult.fail(problem);

            String ref = r.getReferenceNumber();
            switch (r.getStatus()) {
                case READY_TO_PICK_UP:
                    return ActionResult.fail("Request " + ref + " is already approved (Ready to Pick Up).");
                case REJECTED:
                    return ActionResult.fail("Request " + ref + " was rejected and cannot be approved. "
                            + "The resident has to submit a new request.");
                case COMPLETED:
                    return ActionResult.fail("Request " + ref + " is already completed and cannot be approved.");
                case PENDING:
                    return ActionResult.fail("Request " + ref + " has not been reviewed yet. "
                            + "Mark it Under Review and read its information first.");
                default:
                    break; // UNDER_REVIEW: continue
            }

            // All required information must be there before anything is approved.
            List<String> missing = r.getMissingInformation();
            if (!missing.isEmpty()) {
                return ActionResult.fail("Cannot approve request " + ref
                        + ". Missing or invalid information: " + String.join(", ", missing) + ".");
            }

            Status previous = r.getStatus();
            String previousReason = r.getRejectionReason();
            r.markReadyToPickUp();
            if (!save()) {
                r.rollbackTo(previous, previousReason);
                return ActionResult.fail("The approval could not be saved to the data file. Nothing was changed.");
            }
            return ActionResult.ok("Request " + ref + " is APPROVED.\n"
                    + "The resident will now see READY TO PICK UP.\n"
                    + "Pick-up schedule: " + r.getPickUpSchedule());
        } catch (RuntimeException e) {
            return ActionResult.fail("Unexpected error: " + e.getMessage());
        }
    }

    // Pending / Under Review -> Rejected, with a required reason the resident can read later.
    public ActionResult rejectRequest(Request r, String reason, Staff staff) {
        try {
            String problem = checkCommon(r, staff);
            if (problem != null) return ActionResult.fail(problem);

            String ref = r.getReferenceNumber();
            switch (r.getStatus()) {
                case REJECTED:
                    return ActionResult.fail("Request " + ref + " is already rejected.");
                case COMPLETED:
                    return ActionResult.fail("Request " + ref + " is already completed and cannot be rejected.");
                case READY_TO_PICK_UP:
                    return ActionResult.fail("Request " + ref + " is already approved (Ready to Pick Up) "
                            + "and can no longer be rejected.");
                default:
                    break; // PENDING or UNDER_REVIEW: continue
            }

            // The reason is required: not empty and not only spaces.
            String reasonProblem = Validator.checkRejectionReason(reason);
            if (reasonProblem != null) return ActionResult.fail(reasonProblem);

            Status previous = r.getStatus();
            String previousReason = r.getRejectionReason();
            r.reject(reason); // trims the reason and stores it with the request
            if (!save()) {
                r.rollbackTo(previous, previousReason);
                return ActionResult.fail("The rejection could not be saved to the data file. Nothing was changed.");
            }
            return ActionResult.ok("Request " + ref + " has been REJECTED.\n"
                    + "The resident can read the reason in Check Request Status and submit a new request.");
        } catch (RuntimeException e) {
            return ActionResult.fail("Unexpected error: " + e.getMessage());
        }
    }

    /* ---------- Staff ---------- */

    // Returns the staff account if the username and password are correct, otherwise null.
    public Staff authenticate(String username, String password) {
        for (Staff s : db.staffList) {
            if (s.getUsername().equalsIgnoreCase(username) && s.checkPassword(password)) {
                return s;
            }
        }
        return null;
    }
}
