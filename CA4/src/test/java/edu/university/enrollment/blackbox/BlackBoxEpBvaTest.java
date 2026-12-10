package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlackBoxEpBvaTest {

    // 1. Capacity boundaries: B-1=0, B=1, B+1=2, plus negative invalid representative (-5)
    @ParameterizedTest(name = "capacity={0} -> valid={1}")
    @CsvSource({
            "-5, false",
            "0,  false",
            "1,  true",
            "2,  true"
    })
    void constructorCapacityBoundaries(int capacity, boolean valid) {
        if (!valid) {
            assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment(capacity, 100, false));
        } else {
            CourseEnrollment course = new CourseEnrollment(capacity, 100, false);
            assertEquals(capacity, course.getCapacity());
        }
    }

    // 2. Base price boundaries: B-1=-1, B=0, B+1=1, plus normal valid (100)
    @ParameterizedTest(name = "basePrice={0} -> valid={1}")
    @CsvSource({
            "-1,  false",
            "0,   true",
            "1,   true",
            "100, true"
    })
    void constructorBasePriceBoundaries(long basePrice, boolean valid) {
        if (!valid) {
            assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment(1, basePrice, false));
        } else {
            CourseEnrollment course = new CourseEnrollment(1, basePrice, false);
            assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                    course.register(new Participant("u1", 20, 0, false, true), 0));
        }
    }

    // 3. Participant ID partitions: null, blank/whitespace, trimmed valid, duplicate ID
    @ParameterizedTest(name = "blankId=\"{0}\" -> REJECTED")
    @ValueSource(strings = {"", "   ", "\t\n"})
    void blankParticipantIdPartitions(String blankId) {
        CourseEnrollment course = new CourseEnrollment(5, 100, false);
        assertEquals(RegistrationResult.REJECTED, course.register(new Participant(blankId, 20, 0, false, true), 0));
        assertEquals(List.of("REJECTED::EMPTY_ID"), course.getAuditLog());
    }

    @Test
    void participantIdNullTrimAndDuplicatePartitions() {
        assertThrows(NullPointerException.class, () -> new Participant(null, 20, 0, false, true));

        CourseEnrollment course = new CourseEnrollment(5, 100, false);
        // Single-char boundary & whitespace trimming
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                course.register(new Participant("  a  ", 20, 0, false, true), 1));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("a"));

        // Duplicate ID partition
        assertEquals(RegistrationResult.ALREADY_PROCESSED,
                course.register(new Participant("a", 25, 2, false, true), 2));
    }

    // 4. Age validation boundaries: [15, 16, 17] and [99, 100, 101]
    @ParameterizedTest(name = "age={0} -> valid={1}")
    @CsvSource({
            "15,  false",
            "16,  true",
            "17,  true",
            "99,  true",
            "100, true",
            "101, false"
    })
    void ageValidationBoundaries(int age, boolean valid) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        RegistrationResult result = course.register(new Participant("u", age, 0, false, true), 0);
        if (valid) {
            assertEquals(RegistrationResult.PAYMENT_REQUIRED, result);
        } else {
            assertEquals(RegistrationResult.REJECTED, result);
            assertEquals(List.of("REJECTED:u:AGE_OUT_OF_RANGE"), course.getAuditLog());
        }
    }

    // 5. Blacklist partitions: false (valid) vs true (invalid)
    @ParameterizedTest(name = "blacklisted={0}")
    @ValueSource(booleans = {false, true})
    void blacklistPartitions(boolean blacklisted) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        RegistrationResult result = course.register(new Participant("u", 22, 0, blacklisted, true), 0);
        if (blacklisted) {
            assertEquals(RegistrationResult.REJECTED, result);
            assertEquals(List.of("REJECTED:u:BLACKLISTED"), course.getAuditLog());
        } else {
            assertEquals(RegistrationResult.PAYMENT_REQUIRED, result);
        }
    }

    // 6. Completed courses boundaries: -1 (invalid), 0 (5% discount), 1 & 2 (15% discount)
    @ParameterizedTest(name = "completedCourses={0} -> expectedDiscount={1}%")
    @CsvSource({
            "-1, -1",
            "0,   5",
            "1,  15",
            "2,  15"
    })
    void completedCoursesBoundaries(int completedCourses, int expectedDiscount) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        // placementTestPassed=false isolates base discount from loyalty discount
        Participant p = new Participant("u", 22, completedCourses, false, false);
        RegistrationResult result = course.register(p, 0);
        if (expectedDiscount < 0) {
            assertEquals(RegistrationResult.REJECTED, result);
            assertEquals(List.of("REJECTED:u:INVALID_HISTORY"), course.getAuditLog());
        } else {
            assertEquals(RegistrationResult.PAYMENT_REQUIRED, result);
            assertEquals(100 - expectedDiscount, course.getPayableAmount("u"));
        }
    }

    // 7. Course prerequisite partitions across Participant and ScholarshipParticipant
    @ParameterizedTest(name = "scholarship={0}, advanced={1}, passed={2}, waiver={3} -> accepted={4}")
    @CsvSource({
            "false, false, false, false, true",
            "false, true,  true,  false, true",
            "false, true,  false, false, false",
            "true,  true,  false, true,  true",
            "true,  true,  false, false, false"
    })
    void prerequisitePartitions(boolean isScholarship, boolean advanced, boolean passed, boolean waiver, boolean accepted) {
        CourseEnrollment course = new CourseEnrollment(1, 100, advanced);
        Participant p = isScholarship
                ? new ScholarshipParticipant("u", 22, 0, false, passed, 20, waiver)
                : new Participant("u", 22, 0, false, passed);

        RegistrationResult result = course.register(p, 0);
        if (accepted) {
            assertEquals(RegistrationResult.PAYMENT_REQUIRED, result);
        } else {
            assertEquals(RegistrationResult.REJECTED, result);
            assertEquals(List.of("REJECTED:u:PREREQUISITE"), course.getAuditLog());
        }
    }

    // 8. Scholarship percentage boundaries: [-1, 0, 1] and [99, 100, 101]
    @ParameterizedTest(name = "scholarshipPercent={0} -> valid={1}")
    @CsvSource({
            "-1,  false",
            "0,   true",
            "1,   true",
            "99,  true",
            "100, true",
            "101, false"
    })
    void scholarshipPercentBoundaries(int percent, boolean valid) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        ScholarshipParticipant sp = new ScholarshipParticipant("s", 22, 0, false, true, percent, false);
        RegistrationResult result = course.register(sp, 0);
        if (valid) {
            assertEquals(RegistrationResult.PAYMENT_REQUIRED, result);
            assertEquals(100 - Math.max(5, percent), course.getPayableAmount("s"));
        } else {
            assertEquals(RegistrationResult.REJECTED, result);
            assertEquals(List.of("REJECTED:s:INVALID_SCHOLARSHIP"), course.getAuditLog());
        }
    }

    // 9. Dependent boundaries: age <= 30 vs subclass, scholarship vs 15% base threshold, and 100% cap
    @ParameterizedTest(name = "scholarship={0}, age={1}, schPercent={2} -> payable={3}")
    @CsvSource({
            // Regular participant: 15% base + 10% loyalty (=25%) for age 29 & 30; drops to 15% at age 31
            "false, 29, 0,  75",
            "false, 30, 0,  75",
            "false, 31, 0,  85",
            // Scholarship participant at age 31 STILL gets +10% loyalty; threshold is at base 15% (14, 15, 16)
            "true,  31, 14, 75",
            "true,  31, 15, 75",
            "true,  31, 16, 74",
            // 100% discount cap boundary with loyalty (+10%): 89->99%, 90->100%, 91->100%
            "true,  25, 89, 1",
            "true,  25, 90, 0",
            "true,  25, 91, 0"
    })
    void loyaltyAndCapDependentBoundaries(boolean isScholarship, int age, int schPercent, long expectedPayable) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        Participant p = isScholarship
                ? new ScholarshipParticipant("u", age, 1, false, true, schPercent, false)
                : new Participant("u", age, 1, false, true);
        assertEquals(expectedPayable, course.calculatePayableAmount(p));
    }

    // 10. Capacity allocation boundaries: capacity-1, capacity, capacity+1
    @Test
    void capacityAllocationBoundaries() {
        CourseEnrollment course = new CourseEnrollment(2, 100, false);
        // active=0 (< capacity): seat 1 allocated
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(new Participant("u1", 20, 0, false, true), 0));
        // active=1 (< capacity): seat 2 allocated
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(new Participant("u2", 20, 0, false, true), 0));
        // active=2 (== capacity): waitlisted
        assertEquals(RegistrationResult.WAITLISTED, course.register(new Participant("u3", 20, 0, false, true), 0));
        // active=2 (+1 over capacity): still waitlisted
        assertEquals(RegistrationResult.WAITLISTED, course.register(new Participant("u4", 20, 0, false, true), 0));
        assertEquals(List.of("u3", "u4"), course.getWaitlistSnapshot());
    }

    // 11. Failed payment attempts boundaries: 1, 2 (FAILED) -> 3 (LOCKED) -> 4 after expiry (LOCKED)
    @Test
    void failedPaymentAttemptsBoundaries() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(new Participant("u1", 20, 0, false, true), 0);

        assertEquals(PaymentResult.FAILED, course.pay("u1", false, 1));
        assertEquals(1, course.getFailedAttempts("u1"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("u1"));

        assertEquals(PaymentResult.FAILED, course.pay("u1", false, 2));
        assertEquals(2, course.getFailedAttempts("u1"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("u1"));

        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 3));
        assertEquals(3, course.getFailedAttempts("u1"));
        assertEquals(Status.LOCKED, course.getStatus("u1"));
        assertEquals(18, course.getLockedUntil("u1"));

        // 4th failure at unlock time immediately re-locks
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 18));
        assertEquals(4, course.getFailedAttempts("u1"));
        assertEquals(Status.LOCKED, course.getStatus("u1"));
        assertEquals(33, course.getLockedUntil("u1"));
    }

    // 12. Lock expiry boundaries: lockedUntil - 1, lockedUntil, lockedUntil + 1
    @ParameterizedTest(name = "payAtMinute={0} (lockedUntil=25) -> expectedResult={1}")
    @CsvSource({
            "24, LOCKED",
            "25, PAID",
            "26, PAID"
    })
    void lockExpiryBoundaries(long payMinute, PaymentResult expectedResult) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(new Participant("u1", 20, 0, false, true), 0);
        course.pay("u1", false, 10);
        course.pay("u1", false, 10);
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 10)); // lockedUntil = 25

        assertEquals(expectedResult, course.pay("u1", true, payMinute));
    }
}