package com.fabri.ministerium;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReferenceIdTest {
    @Test public void stableIdentifiers() {
        assertEquals("bible:JHN:6:51", ReferenceId.bible("JHN",6,51));
        assertEquals("ccc:1374", ReferenceId.catechism(1374));
        assertEquals("cic:897", ReferenceId.canon(897));
    }
    @Test(expected=IllegalArgumentException.class) public void invalidCanon() { ReferenceId.canon(1753); }
}
