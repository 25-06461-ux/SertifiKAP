package database;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import models.Request;
import models.Staff;

// Everything that gets saved to the file: all requests, staff accounts and the counters.
public class Database implements Serializable {
    private static final long serialVersionUID = 1L;

    // NEW: the data layout version. Files written by older versions do not have this field, so
    // it reads as 0 for them; Repository then keeps a backup copy before upgrading the file.
    static final int CURRENT_VERSION = 3;
    int dataVersion = CURRENT_VERSION;

    final List<Request> requests = new ArrayList<>();
    final List<Staff> staffList = new ArrayList<>();
    int requestCounter = 0; // used to build reference numbers (never resets)
    // The queue number of the latest request and the day it belongs to. The queue number
    // restarts at 1 every new day. (Files saved by older versions simply have no date here;
    // Repository works the real value out from the saved requests, so they still load fine.)
    int queueCounter = 0;
    LocalDate queueCounterDate;
}
