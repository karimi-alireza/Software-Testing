package edu.university.enrollment.whitebox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WhiteBoxCfgEdgePairTest {

    // Path P1: [N1, N2] -> Rejects blank ID immediately at line 79
    @Test
    void cfgPath_P1_emptyId() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        Participant p = new Participant("   ", 20, 0, false, true);

        assertEquals(RegistrationResult.REJECTED, course.register(p, 0));
        assertEquals(List.of("REJECTED::EMPTY_ID"), course.getAuditLog());
    }

    // Path P2: [N1, N3, N4] (Covers Edge-Pair EP1) -> Rejects age out of [16..100] at line 80
    @Test
    void cfgPath_P2_ageOutOfRange_EP1() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        Participant p = new Participant("u1", 15, 0, false, true);

        assertEquals(RegistrationResult.REJECTED, course.register(p, 0));
        assertEquals(List.of("REJECTED:u1:AGE_OUT_OF_RANGE"), course.getAuditLog());
    }

    // Path P3: [N1, N3, N5, N6] (Covers Edge-Pairs EP2, EP3) -> Rejects blacklisted user at line 81
    @Test
    void cfgPath_P3_blacklisted_EP2_EP3() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        Participant p = new Participant("u1", 20, 0, true, true);

        assertEquals(RegistrationResult.REJECTED, course.register(p, 0));
        assertEquals(List.of("REJECTED:u1:BLACKLISTED"), course.getAuditLog());
    }

    // Path P4: [N1, N3, N5, N7, N8] (Covers Edge-Pairs EP2, EP4, EP5) -> Rejects negative history at line 82
    @Test
    void cfgPath_P4_invalidHistory_EP4_EP5() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        Participant p = new Participant("u1", 20, -1, false, true);

        assertEquals(RegistrationResult.REJECTED, course.register(p, 0));
        assertEquals(List.of("REJECTED:u1:INVALID_HISTORY"), course.getAuditLog());
    }

    // Path P5: [N1, N3, N5, N7, N9, N10] (Covers Edge-Pairs EP2, EP4, EP6, EP7) -> Rejects missing prerequisite at line 83
    @Test
    void cfgPath_P5_prerequisiteFailed_EP6_EP7() {
        CourseEnrollment course = new CourseEnrollment(1, 100, true);
        Participant p = new Participant("u1", 20, 0, false, false);

        assertEquals(RegistrationResult.REJECTED, course.register(p, 0));
        assertEquals(List.of("REJECTED:u1:PREREQUISITE"), course.getAuditLog());
    }

    // Path P6: [N1, N3, N5, N7, N9, N11, N14] (Covers Edge-Pairs EP2, EP4, EP6, EP8, EP10) -> Valid regular Participant
    @Test
    void cfgPath_P6_validRegularParticipant_EP8_EP10() {
        CourseEnrollment course = new CourseEnrollment(1, 100, true);
        Participant p = new Participant("u1", 20, 1, false, true);

        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(p, 0));
    }

    // Path P7: [N1, N3, N5, N7, N9, N11, N12, N13] (Covers Edge-Pairs EP2, EP4, EP6, EP8, EP9, EP11) -> Invalid scholarship %
    @Test
    void cfgPath_P7_invalidScholarshipPercent_EP9_EP11() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        ScholarshipParticipant sp = new ScholarshipParticipant("s1", 20, 0, false, true, 105, false);

        assertEquals(RegistrationResult.REJECTED, course.register(sp, 0));
        assertEquals(List.of("REJECTED:s1:INVALID_SCHOLARSHIP"), course.getAuditLog());
    }

    // Path P8: [N1, N3, N5, N7, N9, N11, N12, N14] (Covers Edge-Pairs EP2, EP4, EP6, EP8, EP9, EP12) -> Valid ScholarshipParticipant
    @Test
    void cfgPath_P8_validScholarshipParticipant_EP9_EP12() {
        CourseEnrollment course = new CourseEnrollment(1, 100, true);
        ScholarshipParticipant sp = new ScholarshipParticipant("s1", 20, 0, false, false, 50, true);

        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(sp, 0));
    }
}