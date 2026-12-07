/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2026-12
 */
package swisseph;

import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The JNI bridge itself (swejni.c, 2026-12-03), not the astronomy: array arguments are checked
 * before the C call (null -> NullPointerException, shorter than what C reads or writes ->
 * ArrayIndexOutOfBoundsException) instead of crashing the VM or writing past the Java array,
 * nothing beyond what C writes is touched, and strings travel in the C runtime's code page, so
 * an ephemeris path with Cyrillic letters opens and comes back intact in serr.
 *
 * @author Yura Krymlov
 * @version 1.0, 2026-12
 */
class SwephBridgeTest extends ASwephTest {

    static final int FLAGS = SEFLG_SWIEPH | SEFLG_SPEED;

    @Test
    void calcShortArrayThrows() {
        StringBuilder serr = new StringBuilder();
        ArrayIndexOutOfBoundsException e = assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> SwephExp.swe_calc(J2000, SE_SUN, FLAGS, new double[5], serr));
        assertTrue(e.getMessage().contains("xx: length 5 < 6"), e.getMessage());
    }

    @Test
    void calcNullArrayThrows() {
        assertThrows(NullPointerException.class,
                () -> SwephExp.swe_calc(J2000, SE_SUN, FLAGS, null, new StringBuilder()));
    }

    @Test
    void calcLongerArrayKeepsTail() {
        double[] xx = {0, 0, 0, 0, 0, 0, -7, -8};
        StringBuilder serr = new StringBuilder();
        assertTrue(SwephExp.swe_calc(J2000, SE_SUN, FLAGS, xx, serr) >= 0, serr.toString());
        assertEquals(calc(J2000, SE_SUN, FLAGS)[0], xx[0], 0.);
        assertEquals(-7, xx[6], 0.);
        assertEquals(-8, xx[7], 0.);
    }

    @Test
    void housesGauquelinNeeds37Cusps() {
        double[] ascmc = new double[10];
        assertTrue(SwephExp.swe_houses(J2000, GEOLAT, GEOLON, 'P', new double[13], ascmc) >= 0);
        assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> SwephExp.swe_houses(J2000, GEOLAT, GEOLON, 'G', new double[13], ascmc));
        assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> SwephExp.swe_houses(J2000, GEOLAT, GEOLON, 'P', new double[13], new double[9]));
        double[] cusps = new double[37];
        assertTrue(SwephExp.swe_houses(J2000, GEOLAT, GEOLON, 'G', cusps, ascmc) >= 0);
        assertNotEquals(0., cusps[36]);
    }

    @Test
    void optionalArraysMayBeNull() {
        StringBuilder serr = new StringBuilder();
        double[] xnasc = new double[6];
        assertTrue(SwephExp.swe_nod_aps(J2000, SE_MOON, FLAGS, 0, xnasc, null, null, null, serr) >= 0,
                serr.toString());
        assertNotEquals(0., xnasc[0]);
        double[] attr = new double[20];
        assertTrue(SwephExp.swe_lun_eclipse_how(J2000, FLAGS, null, attr, serr) >= 0, serr.toString());
    }

    @Test
    void scalarOutArraysAreLenient() {
        int[] ymd = new int[2];
        SwephExp.swe_revjul(J2000, SE_GREG_CAL, ymd, null);
        assertArrayEquals(new int[]{2000, 1}, ymd);
    }

    @Test
    void worksFromAnotherThread() throws Exception {
        AtomicReference<Throwable> err = new AtomicReference<>();
        double[] xx = new double[6];
        Thread t = new Thread(() -> {
            try {
                // the C state is thread-local in this DLL: every thread sets its own path
                SwephExp.swe_set_ephe_path(org.swisseph.android.TestFiles.ephePath());
                StringBuilder serr = new StringBuilder();
                assertTrue(SwephExp.swe_calc(J2000, SE_SUN, FLAGS, xx, serr) >= 0, serr.toString());
                assertEquals(0, serr.length(), serr.toString());
                assertThrows(ArrayIndexOutOfBoundsException.class,
                        () -> SwephExp.swe_calc(J2000, SE_SUN, FLAGS, new double[1], serr));
            } catch (Throwable e) {
                err.set(e);
            }
        });
        t.start();
        t.join();
        if (err.get() != null) throw new AssertionError(err.get());
        assertEquals(calc(J2000, SE_SUN, FLAGS)[0], xx[0], 0.);
    }

    /**
     * Before 2026-12-03 the path went to C as modified UTF-8: fopen() on Windows looked for a
     * directory that does not exist and swe_calc() fell back to Moshier.
     */
    @Test
    void cyrillicEphePath() throws Exception {
        String name = "ефемериди-тест";
        String jnu = System.getProperty("sun.jnu.encoding", "UTF-8");
        assumeTrue(Charset.forName(jnu).newEncoder().canEncode(name), "code page " + jnu);
        Path ephe = Paths.get(org.swisseph.android.TestFiles.ephePath());
        String[] files = {"sepl_18.se1", "semo_18.se1"};  // the Sun needs the Moon for the Earth
        for (String f : files) assumeTrue(Files.exists(ephe.resolve(f)), "no " + f);

        Path dir = Files.createTempDirectory(name);
        try {
            SwephExp.swe_set_ephe_path(dir.toString());
            StringBuilder serr = new StringBuilder();
            double[] xx = new double[6];
            int ret = SwephExp.swe_calc(J2000, SE_SUN, FLAGS, xx, serr);
            assertTrue(ret >= 0 && (ret & SEFLG_MOSEPH) != 0, "empty directory: Moshier expected");
            assertTrue(serr.toString().contains(name), "serr: " + serr);

            for (String f : files) Files.copy(ephe.resolve(f), dir.resolve(f), StandardCopyOption.REPLACE_EXISTING);
            SwephExp.swe_set_ephe_path(dir.toString());
            serr.setLength(0);
            ret = SwephExp.swe_calc(J2000, SE_SUN, FLAGS, xx, serr);
            assertTrue((ret & SEFLG_SWIEPH) != 0, "files not opened: " + serr);
            assertEquals(0, serr.length(), serr.toString());
        } finally {
            SwephExp.swe_set_ephe_path(org.swisseph.android.TestFiles.ephePath());
            for (String f : files) Files.deleteIfExists(dir.resolve(f));
            Files.deleteIfExists(dir);
        }
    }
}
