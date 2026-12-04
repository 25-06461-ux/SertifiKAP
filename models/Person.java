package models;

import java.io.Serializable;

// Base class for anyone with a name and a contact number (Request extends this).
// Fields are private: subclasses must use the getters.
public class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String fullName;
    private final String contactNumber;

    public Person(String fullName, String contactNumber) {
        this.fullName = fullName;
        this.contactNumber = contactNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public String getContactNumber() {
        return contactNumber;
    }
}
