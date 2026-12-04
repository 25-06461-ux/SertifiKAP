## UML Class Diagram

```mermaid
classDiagram
    direction TB

    class SertifiKap {
        +main(String[] args) void$
    }

    namespace application {
        class App {
            -Repository repo
            +App(Repository repo)
            +run() void
            -requestDocument() void
            -parseDocumentChoices(String answer, DocumentType[] types) List~DocumentType~
            -printDocuments(Request r) void
            -printReceipt(Request r) void
            -checkStatus() void
            -printRequestDetails(Request r) void
            -adminLogin() void
            -dashboard(Staff staff) void
            -markUnderReview(List~Request~ pending, Staff staff) void
            -approve(Request r, Staff staff) void
            -reject(Request r, Staff staff) void
        }
    }

    namespace database {
        class ActionResult {
            <<final>>
            -boolean success
            -String message
            -ActionResult(boolean success, String message)
            +ok(String message) ActionResult$
            +fail(String message) ActionResult$
            +isSuccess() boolean
            +getMessage() String
        }

        class Database {
            -long serialVersionUID$
            ~int CURRENT_VERSION$
            ~int dataVersion
            ~List~Request~ requests
            ~List~Staff~ staffList
            ~int requestCounter
            ~int queueCounter
            ~LocalDate queueCounterDate
        }

        class Repository {
            -String[][] AUTHORIZED_STAFF$
            -Comparator~Request~ QUEUE_ORDER$
            -String filePath
            -Supplier~LocalDate~ today
            -Database db
            -boolean saveBlocked
            +Repository(String filePath)
            +Repository(String filePath, Supplier~LocalDate~ today)
            -load() boolean
            -makeBackup(File original, String tag) File
            -syncAuthorizedStaff() void
            -save() boolean
            +createRequest(String fullName, LocalDate birthdate, int age, String address, int yearsOfResidency, String contactNumber, String purpose, DocumentType type, LocalDate pickUpDate, String pickUpSlot) Request
            +createRequest(String fullName, LocalDate birthdate, int age, String address, int yearsOfResidency, String contactNumber, String purpose, List~DocumentType~ types, LocalDate pickUpDate, String pickUpSlot) Request
            -nextQueueNumber(LocalDate day) int
            -buildReference(LocalDate day) String
            -referenceExists(String ref) boolean
            +findRequest(String name, String referenceNumber) Request
            +findActiveDuplicate(String name, LocalDate birthdate, List~DocumentType~ documents) Request
            +getPendingQueue() List~Request~
            +getUnderReview() List~Request~
            +getCurrentUnderReview() Request
            +getActiveQueue() List~Request~
            +getQueuePosition(Request request) int
            +getTotalPending() int
            +update() void
            +isAuthorized(Staff staff) boolean
            -checkCommon(Request r, Staff staff) String
            +startReview(Request r, Staff staff) ActionResult
            +approveRequest(Request r, Staff staff) ActionResult
            +rejectRequest(Request r, String reason, Staff staff) ActionResult
            +authenticate(String username, String password) Staff
        }

        class MigratingObjectInputStream["Repository.MigratingObjectInputStream"] {
            <<private static nested>>
            -Map&lt;String, String&gt; OLD_NAMES$
            ~MigratingObjectInputStream(InputStream in)
            #resolveClass(ObjectStreamClass desc) Class~?~
        }
    }

    namespace models {
        class DocumentType {
            <<enumeration>>
            BARANGAY_CLEARANCE
            CERTIFICATE_OF_INDIGENCY
            CERTIFICATE_OF_RESIDENCY
            -String label
            -DocumentType(String label)
            +toString() String
        }

        class Status {
            <<enumeration>>
            PENDING
            UNDER_REVIEW
            READY_TO_PICK_UP
            REJECTED
            COMPLETED
            -String label
            -Status(String label)
            +toString() String
        }

        class Request {
            -long serialVersionUID$
            -String referenceNumber
            -int queueNumber
            -LocalDate requestDate
            -String fullName
            -LocalDate birthdate
            -int age
            -String address
            -int yearsOfResidency
            -String contactNumber
            -String purpose
            -DocumentType documentType
            -List~DocumentType~ documentTypes
            -LocalDate pickUpDate
            -String pickUpSlot
            -Status status
            -String rejectionReason
            +Request(String referenceNumber, int queueNumber, LocalDate requestDate, String fullName, LocalDate birthdate, int age, String address, int yearsOfResidency, String contactNumber, String purpose, DocumentType documentType, LocalDate pickUpDate, String pickUpSlot)
            +Request(String referenceNumber, int queueNumber, LocalDate requestDate, String fullName, LocalDate birthdate, int age, String address, int yearsOfResidency, String contactNumber, String purpose, List~DocumentType~ documentTypes, LocalDate pickUpDate, String pickUpSlot)
            +getReferenceNumber() String
            +getQueueNumber() int
            +getFullName() String
            +getBirthdate() LocalDate
            +getAge() int
            +getAddress() String
            +getYearsOfResidency() int
            +getContactNumber() String
            +getPurpose() String
            +getDocumentType() DocumentType
            +getDocumentTypes() List~DocumentType~
            +getDocumentCount() int
            +getDocumentsLabel() String
            +getPickUpDate() LocalDate
            +getPickUpSlot() String
            +getStatus() Status
            +getRejectionReason() String
            +getRequestDate() LocalDate
            +getQueueDate() LocalDate
            +getQueueLabel() String
            +getPickUpSchedule() String
            +canBeApproved() boolean
            +canBeRejected() boolean
            +getMissingInformation() List~String~
            +markUnderReview() void
            +markReadyToPickUp() void
            +reject(String reason) void
            +rollbackTo(Status previousStatus, String previousReason) void
        }

        class Staff {
            -long serialVersionUID$
            -String username
            -String salt
            -String passwordHash
            +Staff(String username, String password)
            +getUsername() String
            +checkPassword(String password) boolean
            -generateSalt() String$
            -hash(String password, String salt) String$
        }
    }

    namespace utilities {
        class AutoCapFilter {
            -boolean eachWord
            +AutoCapFilter(boolean eachWord)
            +insertString(FilterBypass fb, int offset, String text, AttributeSet attr) void
            +replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) void
            -fix(FilterBypass fb, int offset, String text) String
        }

        class ClipboardUtil {
            +copy(String text) boolean$
        }

        class Holidays {
            -int[][] FIXED$
            -String[] EXTRA_HOLIDAYS$
            +isHoliday(LocalDate date) boolean$
            -easterSunday(int year) LocalDate$
        }

        class Input {
            -Scanner SC$
            +line(String prompt) String$
            +password(String prompt) String$
            +choice(String prompt) int$
            +yesNo(String prompt) boolean$
            +pause() void$
        }

        class Validator {
            -DateTimeFormatter DATE_FMT$
            +DateTimeFormatter PICKUP_FMT$
            +String[] PICKUP_SLOTS$
            +int MAX_REASON_LENGTH$
            +String[] PURPOSES$
            +String OTHER_PURPOSE$
            +int MAX_PURPOSE_LENGTH$
            +int PICKUP_MAX_DAYS_AHEAD$
            +availablePickUpDates() List~LocalDate~$
            +isValidName(String s) boolean$
            +parseBirthdate(String s) LocalDate$
            +computeAge(LocalDate birthdate) int$
            +isValidContact(String s) boolean$
            +capitalizeWords(String s) String$
            +sentenceCase(String s) String$
            +checkRejectionReason(String reason) String$
            +checkPurpose(String selected, String otherText) String$
            +buildPurpose(String selected, String otherText) String$
            +checkDocumentSelection(List~DocumentType~ types) String$
            +earliestPickUpDate() LocalDate$
            +latestPickUpDate() LocalDate$
            +isValidPickUpDate(LocalDate d) boolean$
        }
    }

    namespace gui {
        class SertifiKapGUI {
            ~Color NAVY$
            ~Color BLUE$
            ~Color GOLD$
            ~Color GOLD_SOFT$
            ~Color GREEN$
            ~Color MUTED$
            ~Color SOFT$
            ~Color LINE$
            ~Color DANGER$
            ~Color READONLY_BG$
            -Repository repo
            -CardLayout cards
            -JPanel root
            -Staff currentStaff
            -int loginAttempts
            -JCheckBox[] reqDocChecks
            -JTextField reqName
            -JTextField reqBirth
            -JTextField reqAge
            -JTextField reqYears
            -JTextField reqContact
            -JComboBox~String~ reqPurposeBox
            -JTextField reqPurposeOther
            -JLabel reqPurposeOtherLabel
            -JPanel reqForm
            -DatePickerField reqPickDate
            -JComboBox~String~ reqPickTime
            -JButton reqSubmitBtn
            -boolean submitting
            -JTextField statName
            -JTextField statRef
            -JTextArea statResult
            -Badge statBadge
            -JTextField loginUser
            -JPasswordField loginPass
            -PasswordToggleField loginPassField
            -DefaultTableModel tableModel
            -JTextArea nextDetails
            -JLabel welcomeLabel
            -JButton markReviewBtn
            -JButton approveBtn
            -JButton rejectBtn
            +launch() void$
            ~SertifiKapGUI()
            -show(String name) void
            ~mix(Color a, Color b, double t) Color$
            ~luminance(Color c) double$
            ~wordmark(float size) JLabel$
            ~label(String text, int size, boolean bold, Color color) JLabel$
            ~button(String text, Color bg, Color fg) RoundedButton$
            -styleField(JComponent field) void
            -header(String title, String buttonText, Runnable action) JPanel
            -header(String title, String buttonText, Runnable action, JComponent east) JPanel
            -formPanel() JPanel
            -row(JPanel p, int y, String text, JComponent field) JLabel
            -centered(JComponent card) JScrollPane
            -cardWithTitle(String title, JComponent content) RoundedPanel
            -textArea(int rows) JTextArea
            ~warn(String msg) void
            ~error(String msg) void
            ~info(String msg) void
            ~confirm(String message, String title, int messageType) boolean
            ~askText(String message, String title) String
            -toInt(String s) Integer
            -describe(Request r) String
            -describeDocuments(Request r) String
            -buildHome() JPanel
            -buildRequest() JPanel
            -updatePurposeOtherVisibility() void
            -selectedDocuments() List~DocumentType~
            -submitRequest() void
            ~showReceipt(Request r) void
            -buildStatus() JPanel
            -checkStatus() void
            -buildLogin() JPanel
            -doLogin() void
            -buildDashboard() JPanel
            -refreshDashboard() void
            -logout() void
            -markUnderReview() void
            -approve() void
            -reject() void
        }

        class GradientPanel["SertifiKapGUI.GradientPanel"] {
            <<static nested>>
            ~GradientPanel(LayoutManager layout)
            #paintComponent(Graphics g) void
        }

        class RoundedPanel["SertifiKapGUI.RoundedPanel"] {
            <<static nested>>
            -int arc
            ~RoundedPanel(LayoutManager layout, int pad)
            #paintComponent(Graphics g) void
        }

        class RoundedButton["SertifiKapGUI.RoundedButton"] {
            <<static nested>>
            -Color base
            -boolean over
            -boolean down
            ~RoundedButton(String text, Color bg, Color fg)
            -fill() Color
            #paintComponent(Graphics g) void
        }

        class Badge["SertifiKapGUI.Badge"] {
            <<static nested>>
            -Color fill
            ~Badge()
            ~set(String text, Color fill, Color textColor) void
            #paintComponent(Graphics g) void
        }

        class Logo["SertifiKapGUI.Logo"] {
            <<static nested>>
            -int size
            ~Logo(int size)
            #paintComponent(Graphics g) void
            ~drawLogo(Graphics2D g2, int size) void$
            ~toImage(int size) BufferedImage$
        }

        class ReceiptCard["SertifiKapGUI.ReceiptCard"] {
            <<public static nested>>
            +ReceiptCard(Request r, int position, int total)
            -addDetail(JPanel p, int y, String key, String value) void$
        }

        class CalendarPanel {
            -long serialVersionUID$
            -DateTimeFormatter TITLE_FMT$
            -String[] WEEKDAYS$
            -Color DISABLED_TEXT$
            -Supplier~LocalDate~ earliest
            -Supplier~LocalDate~ latest
            -Predicate~LocalDate~ allowed
            -Consumer~LocalDate~ onPick
            -YearMonth shown
            -LocalDate selected
            -JLabel title
            -JPanel grid
            -NavButton prev
            -NavButton next
            -Map&lt;LocalDate, DayButton&gt; dayButtons
            +CalendarPanel(Supplier~LocalDate~ earliest, Supplier~LocalDate~ latest, Predicate~LocalDate~ allowed, LocalDate selected, Consumer~LocalDate~ onPick)
            +getShownMonth() YearMonth
            +getSelectedDate() LocalDate
            +isSelectable(LocalDate d) boolean
            +getDayButton(LocalDate d) JButton
            +getPreviousButton() JButton
            +getNextButton() JButton
            +showMonth(YearMonth month) void
            -repaintDays() void
        }

        class DayButton["CalendarPanel.DayButton"] {
            <<private inner>>
            -long serialVersionUID$
            ~LocalDate date
            -boolean over
            ~DayButton(LocalDate date)
            #paintComponent(Graphics g) void
        }

        class NavButton["CalendarPanel.NavButton"] {
            <<private static nested>>
            -long serialVersionUID$
            -boolean left
            -boolean over
            ~NavButton(boolean left)
            #paintComponent(Graphics g) void
        }

        class DatePickerField {
            -long serialVersionUID$
            -Supplier~LocalDate~ earliest
            -Supplier~LocalDate~ latest
            -Predicate~LocalDate~ allowed
            -JLabel text
            -IconButton icon
            -JPopupMenu popup
            -LocalDate selected
            -Consumer~LocalDate~ listener
            +DatePickerField()
            +DatePickerField(Supplier~LocalDate~ earliest, Supplier~LocalDate~ latest, Predicate~LocalDate~ allowed)
            +getSelectedDate() LocalDate
            +setSelectedDate(LocalDate date) void
            +setDateListener(Consumer~LocalDate~ listener) void
            +refreshRange() void
            +getCalendarButton() JButton
            +createCalendar(Consumer~LocalDate~ onPick) CalendarPanel
            -togglePopup() void
            -updateText() void
        }

        class IconButton["DatePickerField.IconButton"] {
            <<private static nested>>
            -long serialVersionUID$
            -boolean over
            ~IconButton()
            #paintComponent(Graphics g) void
        }

        class PasswordToggleField {
            -long serialVersionUID$
            -JPasswordField field
            -EyeButton eye
            -char hiddenEchoChar
            -boolean passwordVisible
            +PasswordToggleField()
            +getPasswordField() JPasswordField
            +getToggleButton() JButton
            +isPasswordVisible() boolean
            +setPasswordVisible(boolean visible) void
            +hidePassword() void
            +addActionListener(ActionListener l) void
            -updateEye() void
        }

        class EyeButton["PasswordToggleField.EyeButton"] {
            <<private inner>>
            -long serialVersionUID$
            -boolean over
            ~EyeButton()
            #paintComponent(Graphics g) void
        }
    }

    class Serializable {
        <<external interface>>
    }
    class ObjectInputStream {
        <<external Java class>>
    }
    class DocumentFilter {
        <<external Java class>>
    }

    SertifiKap ..> App : constructs and runs
    SertifiKap ..> Repository : constructs
    SertifiKap ..> SertifiKapGUI : calls launch

    App --> "0..1" Repository : repo
    App ..> Request : displays and processes
    App ..> Staff : method parameters
    App ..> DocumentType : selects documents
    App ..> ActionResult : reads outcome
    App ..> Input : reads console input
    App ..> Validator : validates
    App ..> ClipboardUtil : copies reference

    Repository --> "1" Database : db after initialization
    Repository ..> MigratingObjectInputStream : creates during load
    ObjectInputStream <|-- MigratingObjectInputStream
    Repository ..> Request : creates and processes
    Repository ..> Staff : creates and authenticates
    Repository ..> DocumentType : request parameters
    Repository ..> Status : checks state
    Repository ..> Validator : validates
    Repository ..> ActionResult : creates results

    Database --> "0..*" Request : requests
    Database --> "0..*" Staff : staffList
    Database ..|> Serializable
    Request ..|> Serializable
    Staff ..|> Serializable

    Request --> "0..1" DocumentType : documentType
    Request --> "0..*" DocumentType : documentTypes
    Request --> "0..1" Status : status
    Request ..> Validator : validates and formats
    Validator ..> DocumentType : validates selection
    Validator ..> Holidays : excludes holidays
    DocumentFilter <|-- AutoCapFilter

    SertifiKapGUI --> "1" Repository : repo
    SertifiKapGUI --> "0..1" Staff : currentStaff
    SertifiKapGUI *-- "1" DatePickerField : reqPickDate
    SertifiKapGUI *-- "1" PasswordToggleField : loginPassField
    SertifiKapGUI *-- "1" Badge : statBadge
    SertifiKapGUI ..> Request : submits and displays
    SertifiKapGUI ..> DocumentType : document choices
    SertifiKapGUI ..> ActionResult : reads outcome
    SertifiKapGUI ..> Validator : validates
    SertifiKapGUI ..> AutoCapFilter : installs filters
    SertifiKapGUI ..> ClipboardUtil : copies reference
    SertifiKapGUI ..> GradientPanel : creates pages
    SertifiKapGUI ..> RoundedPanel : creates cards
    SertifiKapGUI ..> RoundedButton : creates buttons
    SertifiKapGUI ..> Logo : creates logo
    SertifiKapGUI ..> ReceiptCard : creates receipt

    RoundedPanel <|-- ReceiptCard
    ReceiptCard ..> Request : constructor argument
    ReceiptCard ..> Logo : creates
    ReceiptCard ..> Validator : date formatter
    ReceiptCard ..> SertifiKapGUI : static UI helpers
    RoundedPanel ..> SertifiKapGUI : theme color
    RoundedButton ..> SertifiKapGUI : color helpers
    Badge ..> SertifiKapGUI : theme color
    Logo ..> SertifiKapGUI : theme colors

    DatePickerField *-- "1" IconButton : icon
    DatePickerField ..> CalendarPanel : creates popup calendar
    DatePickerField ..> Validator : range and formatting
    DatePickerField ..> Holidays : allowed predicate
    DatePickerField ..> SertifiKapGUI : theme colors
    IconButton ..> SertifiKapGUI : theme colors

    CalendarPanel *-- "2" NavButton : prev and next
    CalendarPanel *-- "0..31" DayButton : dayButtons
    DayButton --> "1" CalendarPanel : enclosing instance
    CalendarPanel ..> SertifiKapGUI : theme colors
    DayButton ..> SertifiKapGUI : theme colors
    NavButton ..> SertifiKapGUI : theme colors

    PasswordToggleField *-- "1" EyeButton : eye
    EyeButton --> "1" PasswordToggleField : enclosing instance
    PasswordToggleField ..> SertifiKapGUI : theme colors
    EyeButton ..> SertifiKapGUI : theme colors

    note for SertifiKap "Default package. Starts GUI or console mode."
    note for SertifiKapGUI "Extends JFrame. Standard Swing classes are omitted as nodes."
    note for GradientPanel "Extends JPanel."
    note for RoundedPanel "Extends JPanel."
    note for RoundedButton "Extends JButton."
    note for Badge "Extends JLabel."
    note for Logo "Extends JComponent."
    note for CalendarPanel "Extends JPanel. DayButton and NavButton extend JButton."
    note for DatePickerField "Extends JPanel. IconButton extends JButton."
    note for PasswordToggleField "Extends JPanel. EyeButton extends JButton."
    note for Request "Repository requires at least one document. Constructors allow an empty list. rollbackTo permits a null status."
    note for MigratingObjectInputStream "Constructor throws IOException. resolveClass throws IOException and ClassNotFoundException."
    note for AutoCapFilter "insertString, replace and fix throw BadLocationException."
     
```
