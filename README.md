## UML Class Diagram

```mermaid
import java.awt.GraphicsEnvironment;

import application.App;
import database.Repository;
import gui.SertifiKapGUI;

/**
 * SertifiKap - Barangay Document Request & Queue System
 *
 * Compile (from the SertifiKAP2 folder):
 *      javac -d out src/SertifiKap.java src/models/*.java src/database/*.java src/utilities/*.java src/application/*.java src/gui/*.java
 * Run:
 *      java -cp out SertifiKap            -> opens the window (GUI)
 *      java -cp out SertifiKap console    -> text version in the terminal
 *
 * Data is saved automatically to "sertifikap_data.dat" in the working folder.
 */
public class SertifiKap {
    // Program entry point: opens the GUI by default. Use the "console" argument for the
    // text version. If the computer has no screen, it falls back to the text version.
    public static void main(String[] args) {
        boolean wantsConsole = args.length > 0 && args[0].equalsIgnoreCase("console");
        if (wantsConsole || GraphicsEnvironment.isHeadless()) {
            new App(new Repository("sertifikap_data.dat")).run();
        } else {
            SertifiKapGUI.launch();
        }
    }
}
```
