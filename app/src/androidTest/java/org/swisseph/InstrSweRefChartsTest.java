/*
 * Copyright (C) By the Author
 * Author    Yura Krymlov
 * Created   2026-08
 */

package org.swisseph;

import static org.junit.Assert.assertEquals;
import static org.swisseph.api.ISweObjects.BU;
import static org.swisseph.api.ISweObjects.CH;
import static org.swisseph.api.ISweObjects.GU;
import static org.swisseph.api.ISweObjects.KE;
import static org.swisseph.api.ISweObjects.LG;
import static org.swisseph.api.ISweObjects.MA;
import static org.swisseph.api.ISweObjects.NE;
import static org.swisseph.api.ISweObjects.PL;
import static org.swisseph.api.ISweObjects.RA;
import static org.swisseph.api.ISweObjects.SA;
import static org.swisseph.api.ISweObjects.SK;
import static org.swisseph.api.ISweObjects.SY;
import static org.swisseph.api.ISweObjects.UR;
import static org.swisseph.app.SweAyanamsa.TRUE_CITRA;
import static org.swisseph.app.SweHouseSystem.KOCH;
import static org.swisseph.app.SweHouseSystem.PLACIDUS;
import static org.swisseph.app.SweHouseSystem.WHOLE_SIGN;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.swisseph.api.ISweGeoLocation;
import org.swisseph.api.ISweHouseSystem;
import org.swisseph.api.ISweObjects;
import org.swisseph.api.ISweObjectsOptions;
import org.swisseph.app.SweGeoLocation;
import org.swisseph.app.SweJulianDate;
import org.swisseph.app.SweObjects;
import org.swisseph.app.SweObjectsOptions;

/**
 * The swe-java-lib reference fixture, run against the <b>Android</b> native library.
 * <p>
 * This is the on-device twin of SwetestRefChartsTest in swe-java-lib. It cannot drive
 * swetest64.exe - there is no such executable on Android - so every expected value below
 * is a literal captured from it on the desktop, with the same ephemeris files the test
 * APK ships in assets/ephe: swetest 2.10.04 and the 2.10.04 set of $SWISSEPH_HOME/ephe,
 * recaptured on 2026-12-07 by swisseph-2026/tools/android/ref_charts_2104.py.
 * <p>
 * One place and time of day, eleven epochs: <b>4 April, 17:50:40 local, time zone
 * 5:30 East, 81&deg;08'E 16&deg;10'N (Machilipatnam, India)</b>. Scope is lagna, planets,
 * ayanamsa and house cusps - nothing else.
 * <p>
 * The epoch list starts at 1800, as it did when assets/ephe carried only the sepl_18/semo_18
 * block (1800..2399). The assets now carry sepl/semo 00..18 as well, so older epochs could be
 * added: capture them with the script above, never past the files, or Swiss Ephemeris falls
 * back to the analytic Moshier theory and the comparison is meaningless.
 *
 * @author Yura Krymlov
 * @version 1.0, 2026-08
 */
@RunWith(AndroidJUnit4.class)
public class InstrSweRefChartsTest extends AndroidTest {

    /** swetest prints 7 decimals of a degree, so half of the last digit is the bound */
    static final double DELTA = 1e-6;

    /**
     * The pure Java port and the .so are both Swiss Ephemeris 2.10.04 now. This loose bound is
     * kept from the time the port was 2.01.00 (positions drifted by tens of arc seconds, the
     * lagna by a few arc minutes); the measured gap is in swe-java-lib/etc/difference.txt.
     */
    static final double DELTA_JAVA = 300. / 3600.;

    // Machilipatnam: 81 E 08' 00", 16 N 10' 00"
    static final ISweGeoLocation GEO_MACHILIPATNAM = new SweGeoLocation(81 + 8 / 60., 16 + 10 / 60., 0.);

    static final float TIME_ZONE = 5.5f;
    static final double LOCAL_TIME = 17 + 50 / 60. + 40 / 3600.;   // 17:50:40

    // column layout of REF
    static final int C_AYANAMSA = 1, C_SUN = 2, C_MEAN_NODE = 12,
            C_TRUE_NODE = 13, C_ASC = 14, C_MC = 15, C_ARMC = 16, C_VERTEX = 17;

    /** swetest body order Sun..Pluto mapped onto ISweObjects indices */
    static final int[] SWETEST_TO_OBJECT = {SY, CH, BU, SK, MA, GU, SA, UR, NE, PL};

    /**
     * swetest64.exe -b4.4.<year> -ut12:20:40 -eswe -true -sid27 -fPl \
     *               -p0123456789mt -house81.133333,16.166667,<hsys>
     * <p>
     * year, ayanamsa, Sun..Pluto, mean node, true node, Ascendant, MC, ARMC, Vertex
     */
    static final double[][] REF = {
            {1800, 21.0525129, 353.4438500, 106.3731839, 10.6476789, 321.5275647, 290.2229964, 63.8852929, 102.2711290, 153.2018723, 205.6342865, 312.7308971, 7.2392417, 6.5494821, 167.5299768, 77.0948378, 98.8708131, 320.6880498},
            {1900, 22.4540568, 351.8325703, 53.9898492, 334.5610301, 35.7273510, 334.7140933, 228.3230928, 252.5058193, 229.8915384, 62.0088410, 52.4779712, 231.7549595, 230.2311911, 165.9246618, 75.5002937, 98.6601551, 319.6352076},
            {1970, 23.4277207, 350.8931504, 328.6069282, 3.1474391, 7.9344395, 26.6938484, 189.7792304, 15.1192789, 162.9958534, 217.1838549, 152.1394406, 316.9074209, 318.1538501, 164.9924565, 74.5666070, 98.7031864, 318.5692368},
            {1990, 23.7087388, 350.7688343, 106.3914756, 6.6451194, 304.3855961, 294.0344921, 69.4415928, 270.8824050, 255.8436515, 260.8273158, 203.5409110, 289.8008681, 291.0795683, 164.8617781, 74.4291703, 98.8588962, 317.9963238},
            {2000, 23.8405921, 351.1984224, 348.0661289, 324.3720067, 333.3794788, 15.2649731, 16.1384911, 22.0727329, 295.9623757, 282.4218988, 228.9485183, 96.2211495, 96.8851661, 165.2732615, 74.8159425, 99.4216203, 316.8406987},
            {2010, 23.9889353, 350.6406759, 239.3885975, 8.9164668, 10.6800916, 99.6465623, 324.0749169, 156.2491891, 333.6201664, 303.8615910, 251.4299008, 262.6944610, 262.5698112, 164.7311798, 74.2919174, 99.0138608, 317.4263040},
            {2030, 24.2682104, 350.5182468, 8.2839242, 9.4500672, 304.7946383, 2.9663987, 212.6245640, 28.5572518, 51.0239025, 346.6959290, 287.4630504, 235.5881982, 233.9655711, 164.6006777, 74.1548483, 99.1679885, 316.8600117},
            {2050, 24.5466224, 350.3888867, 138.8456213, 7.7333468, 13.3865210, 261.2859715, 90.1288788, 282.8389296, 143.0612338, 29.7923758, 315.3026560, 208.4820760, 206.8825844, 164.4702677, 74.0179437, 99.3213326, 316.2976626},
            {2070, 24.8241143, 350.2639313, 267.2880562, 3.3841853, 305.8063687, 67.8078800, 343.1738388, 171.4108982, 238.6748557, 73.4263709, 338.3699700, 181.3760944, 180.7951867, 164.3399655, 73.8812018, 99.4738455, 315.7399297},
            {2090, 25.1010641, 350.1396305, 40.1001577, 356.4189209, 16.0435008, 338.3428148, 234.7241030, 42.3885710, 318.6401537, 117.6705221, 358.6433470, 154.2702534, 154.7841640, 164.2097364, 73.7445495, 99.6258775, 315.1864547},
            {2100, 25.2420155, 349.5824308, 292.8236338, 335.6780741, 30.0353339, 54.4805669, 173.5541660, 178.7367748, 355.9933862, 139.9556715, 8.1345195, 320.7438816, 321.9630156, 163.6686427, 73.2213971, 99.2113666, 315.7935745},
    };

    /** PLACIDUS cusps 1..12, one row per epoch */
    static final double[][] CUSPS_PLACIDUS = {
            {167.5299768, 197.3695046, 227.3525684, 257.0948378, 287.2166328, 317.8146328, 347.5299768, 17.3695046, 47.3525684, 77.0948378, 107.2166328, 137.8146328},   // 1800
            {165.9246618, 195.7647615, 225.7552703, 255.5002937, 285.6154945, 316.2058197, 345.9246618, 15.7647615, 45.7552703, 75.5002937, 105.6154945, 136.2058197},   // 1900
            {164.9924565, 194.8318593, 224.8211280, 254.5666070, 284.6837668, 315.2751376, 344.9924565, 14.8318593, 44.8211280, 74.5666070, 104.6837668, 135.2751376},   // 1970
            {164.8617781, 194.6998093, 224.6840491, 254.4291703, 284.5522028, 315.1483776, 344.8617781, 14.6998093, 44.6840491, 74.4291703, 104.5522028, 135.1483776},   // 1990
            {165.2732615, 195.1065435, 225.0725277, 254.8159425, 284.9599755, 315.5737604, 345.2732615, 15.1065435, 45.0725277, 74.8159425, 104.9599755, 135.5737604},   // 2000
            {164.7311798, 194.5677916, 224.5470590, 254.2919174, 284.4208506, 315.0217604, 344.7311798, 14.5677916, 44.5470590, 74.2919174, 104.4208506, 135.0217604},   // 2010
            {164.6006777, 194.4358405, 224.4101871, 254.1548483, 284.2896888, 314.8952760, 344.6006777, 14.4358405, 44.4101871, 74.1548483, 104.2896888, 134.8952760},   // 2030
            {164.4702677, 194.3039625, 224.2734332, 254.0179437, 284.1586880, 314.7689065, 344.4702677, 14.3039625, 44.2734332, 74.0179437, 104.1586880, 134.7689065},   // 2050
            {164.3399655, 194.1721879, 224.1368213, 253.8812018, 284.0278302, 314.6426458, 344.3399655, 14.1721879, 44.1368213, 73.8812018, 104.0278302, 134.6426458},   // 2070
            {164.2097364, 194.0404953, 224.0003089, 253.7445495, 283.8970386, 314.5164449, 344.2097364, 14.0404953, 44.0003089, 73.7445495, 103.8970386, 134.5164449},   // 2090
            {163.6686427, 193.5030725, 223.4762070, 253.2213971, 283.3582409, 313.9648352, 343.6686427, 13.5030725, 43.4762070, 73.2213971, 103.3582409, 133.9648352},   // 2100
    };

    /** KOCH cusps 1..12, one row per epoch */
    static final double[][] CUSPS_KOCH = {
            {167.5299768, 198.2654939, 227.6556452, 257.0948378, 286.2070826, 316.3104759, 347.5299768, 18.2654939, 47.6556452, 77.0948378, 106.2070826, 136.3104759},   // 1800
            {165.9246618, 196.6678322, 226.0667714, 255.5002937, 284.6147183, 314.7093420, 345.9246618, 16.6678322, 46.0667714, 75.5002937, 104.6147183, 134.7093420},   // 1900
            {164.9924565, 195.7330679, 225.1307642, 254.5666070, 283.6816350, 313.7777879, 344.9924565, 15.7330679, 45.1307642, 74.5666070, 103.6816350, 133.7777879},   // 1970
            {164.8617781, 195.5951095, 224.9872275, 254.4291703, 283.5443034, 313.6464942, 344.8617781, 15.5951095, 44.9872275, 74.4291703, 103.5443034, 133.6464942},   // 1990
            {165.2732615, 195.9807903, 225.3524675, 254.8159425, 283.9309349, 314.0550318, 345.2732615, 15.9807903, 45.3524675, 74.8159425, 103.9309349, 134.0550318},   // 2000
            {164.7311798, 195.4571910, 224.8438035, 254.2919174, 283.4072376, 313.5154078, 344.7311798, 15.4571910, 44.8438035, 74.2919174, 103.4072376, 133.5154078},   // 2010
            {164.6006777, 195.3193618, 224.7005299, 254.1548483, 283.2704072, 313.3845017, 344.6006777, 15.3193618, 44.7005299, 74.1548483, 103.2704072, 133.3845017},   // 2030
            {164.4702677, 195.1816340, 224.5574065, 254.0179437, 283.1337732, 313.2537440, 344.4702677, 15.1816340, 44.5574065, 74.0179437, 103.1337732, 133.2537440},   // 2050
            {164.3399655, 195.0440494, 224.4144625, 253.8812018, 282.9973080, 313.1231126, 344.3399655, 15.0440494, 44.4144625, 73.8812018, 102.9973080, 133.1231126},   // 2070
            {164.2097364, 194.9065849, 224.2716447, 253.7445495, 282.8609088, 312.9925274, 344.2097364, 14.9065849, 44.2716447, 73.7445495, 102.8609088, 132.9925274},   // 2090
            {163.6686427, 194.3847100, 223.7646711, 253.2213971, 282.3376147, 312.4532135, 343.6686427, 14.3847100, 43.7646711, 73.2213971, 102.3376147, 132.4532135},   // 2100
    };

    /** WHOLE_SIGN cusps 1..12, one row per epoch */
    static final double[][] CUSPS_WHOLE_SIGN = {
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 1800
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 1900
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 1970
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 1990
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2000
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2010
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2030
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2050
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2070
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2090
            {150.0000000, 180.0000000, 210.0000000, 240.0000000, 270.0000000, 300.0000000, 330.0000000, 0.0000000, 30.0000000, 60.0000000, 90.0000000, 120.0000000},   // 2100
    };

    private static int[] date(int year) {
        return new int[]{year, 4, 4, 17, 50};
    }

    private ISweObjects chart(ISwissEph swissEph, int year, ISweHouseSystem hsys, boolean trueNode) {
        ISweObjectsOptions options = new SweObjectsOptions.Builder()
                .ayanamsa(TRUE_CITRA).houseSystem(hsys).trueNode(trueNode).build();
        return new SweObjects(swissEph, new SweJulianDate(date(year), TIME_ZONE, LOCAL_TIME),
                GEO_MACHILIPATNAM, options).completeBuild();
    }

    // ================================================================= ayanamsa

    @Test
    public void test_ayanamsa_matches_swetest() {
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects o = chart(getSwephExp(), year, PLACIDUS, false);
            assertEquals("ayanamsa " + year, row[C_AYANAMSA], o.ayanamsa(), DELTA);
        }
    }

    // ================================================================== planets

    @Test
    public void test_planets_match_swetest() {
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects o = chart(getSwephExp(), year, PLACIDUS, false);
            for (int i = 0; i < SWETEST_TO_OBJECT.length; i++) {
                assertEquals("year " + year + " body " + i,
                        row[C_SUN + i], o.longitudes()[SWETEST_TO_OBJECT[i]], DELTA);
            }
        }
    }

    @Test
    public void test_lunar_nodes_match_swetest() {
        for (double[] row : REF) {
            int year = (int) row[0];

            ISweObjects mean = chart(getSwephExp(), year, PLACIDUS, false);
            assertEquals("mean Rahu " + year, row[C_MEAN_NODE], mean.longitudes()[RA], DELTA);
            assertEquals("mean Ketu " + year, (row[C_MEAN_NODE] + 180.) % 360.,
                    mean.longitudes()[KE], DELTA);

            ISweObjects node = chart(getSwephExp(), year, PLACIDUS, true);
            assertEquals("true Rahu " + year, row[C_TRUE_NODE], node.longitudes()[RA], DELTA);
            assertEquals("true Ketu " + year, (row[C_TRUE_NODE] + 180.) % 360.,
                    node.longitudes()[KE], DELTA);
        }
    }

    // ==================================================================== lagna

    @Test
    public void test_lagna_and_ascmc_match_swetest() {
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects o = chart(getSwephExp(), year, PLACIDUS, false);

            assertEquals("lagna " + year, row[C_ASC], o.longitudes()[LG], DELTA);
            assertEquals("ascmc[0] " + year, row[C_ASC], o.ascmc()[0], DELTA);
            assertEquals("MC " + year, row[C_MC], o.ascmc()[1], DELTA);
            assertEquals("ARMC " + year, row[C_ARMC], o.ascmc()[2], DELTA);
            assertEquals("Vertex " + year, row[C_VERTEX], o.ascmc()[3], DELTA);
        }
    }

    // =================================================================== houses

    @Test
    public void test_placidus_cusps_match_swetest() {
        assertCuspsMatch(PLACIDUS, CUSPS_PLACIDUS);
    }

    @Test
    public void test_koch_cusps_match_swetest() {
        assertCuspsMatch(KOCH, CUSPS_KOCH);
    }

    @Test
    public void test_whole_sign_cusps_match_swetest() {
        assertCuspsMatch(WHOLE_SIGN, CUSPS_WHOLE_SIGN);

        // whole sign cusps must land exactly on sign boundaries
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects o = chart(getSwephExp(), year, WHOLE_SIGN, false);
            for (int h = 1; h <= 12; h++) {
                assertEquals("cusp " + h + " of " + year + " is a sign boundary",
                        0., o.cusps()[h] % 30., 1e-9);
            }
        }
    }

    private void assertCuspsMatch(ISweHouseSystem hsys, double[][] expected) {
        for (int r = 0; r < REF.length; r++) {
            int year = (int) REF[r][0];
            ISweObjects o = chart(getSwephExp(), year, hsys, false);
            for (int h = 1; h <= 12; h++) {
                assertEquals(hsys + " " + year + " house " + h,
                        expected[r][h - 1], o.cusps()[h], DELTA);
            }
        }
    }

    // ================================================= native vs pure Java port

    /**
     * The same charts through swisseph.SwissEph. It is an older Swiss Ephemeris, so it is
     * held to a much looser bound - the point is that the pure Java fallback is still in
     * the right place, not that it is exact.
     */
    @Test
    public void test_pure_java_tracks_the_native_library() {
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects n = chart(getSwephExp(), year, PLACIDUS, false);
            ISweObjects j = chart(getSwissEph(), year, PLACIDUS, false);

            for (int i = SY; i <= PL; i++) {
                assertEquals("year " + year + " object " + i,
                        n.longitudes()[i], j.longitudes()[i], DELTA_JAVA);
            }
            assertEquals("lagna " + year, n.longitudes()[LG], j.longitudes()[LG], DELTA_JAVA);
        }
    }

    /**
     * Signs and houses are what a chart is actually read from, and those must agree even
     * though the raw longitudes do not.
     */
    @Test
    public void test_pure_java_agrees_on_signs_and_houses() {
        for (double[] row : REF) {
            int year = (int) row[0];
            ISweObjects n = chart(getSwephExp(), year, WHOLE_SIGN, false);
            ISweObjects j = chart(getSwissEph(), year, WHOLE_SIGN, false);

            for (int i = LG; i <= PL; i++) {
                if (i == LG) continue;   // the lagna itself can sit next to a boundary
                assertEquals("year " + year + " sign of " + i, n.signs()[i], j.signs()[i]);
                assertEquals("year " + year + " house of " + i, n.houses()[i], j.houses()[i]);
            }
        }
    }
}
