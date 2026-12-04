## UML Class Diagram

```mermaid

classDiagram
    direction TB

    class SertifiKap {
        +main(String[] args)
    }

    class App {
        -Repository repo
        +run()
        -requestDocument()
        -checkStatus()
        -adminLogin()
        -approve()
        -reject()
    }

    class SertifiKapGUI {
        -Repository repo
        -Staff currentStaff
        +launch()
        -submitRequest()
        -checkStatus()
        -doLogin()
        -approve()
        -reject()
    }

    class Repository {
        -String filePath
        -Database db
        +createRequest()
        +findRequest()
        +getPendingQueue()
        +approveRequest()
        +rejectRequest()
        +authenticate()
    }

    class Database {
        +List~Request~ requests
        +List~Staff~ staffList
        +int queueCounter
    }

    class Request {
        -String referenceNumber
        -int queueNumber
        -String fullName
        -String address
        -String contactNumber
        -String purpose
        -Status status
        +getReferenceNumber()
        +getQueueNumber()
        +getStatus()
        +markReadyToPickUp()
        +reject()
    }

    class Staff {
        -String username
        -String passwordHash
        +getUsername()
        +checkPassword()
    }

    class DocumentType {
        <<enumeration>>
        BARANGAY_CLEARANCE
        CERTIFICATE_OF_INDIGENCY
        CERTIFICATE_OF_RESIDENCY
    }

    class Status {
        <<enumeration>>
        PENDING
        UNDER_REVIEW
        READY_TO_PICK_UP
        REJECTED
        COMPLETED
    }

    class Validator {
        +isValidName()
        +parseBirthdate()
        +isValidContact()
        +checkPurpose()
    }

    SertifiKap ..> App
    SertifiKap ..> SertifiKapGUI

    App --> Repository
    SertifiKapGUI --> Repository

    Repository --> Database
    Database --> Request
    Database --> Staff

    Request --> DocumentType
    Request --> Status

    Repository ..> Validator

     
```
