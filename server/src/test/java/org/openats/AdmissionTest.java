package org.openats;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AdmissionTest {
    @Test void closedBeforeSpringStarts(@TempDir Path root) throws Exception {
        Path gate = root.resolve("ADMISSION");
        assertThrows(IllegalStateException.class, () -> OpenAtsApplication.checkAdmission(gate.toString()));
        Files.writeString(gate,"ISOLATED");
        assertThrows(IllegalStateException.class, () -> OpenAtsApplication.checkAdmission(gate.toString()));
        Files.writeString(gate,"OPEN\n");
        OpenAtsApplication.checkAdmission(gate.toString());
    }
}
