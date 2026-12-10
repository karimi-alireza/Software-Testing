package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static edu.university.enrollment.CourseEnrollment.*;
import static org.junit.jupiter.api.Assertions.*;

class CourseEnrollmentTest {
    private Participant participant(String id) {
        return new Participant(id, 20, 0, false, true);
    }

    @Test
    void constructorAndUnknownParticipants() {
        assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment(0, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment(-1, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new CourseEnrollment(1, -1, false));
        CourseEnrollment course = new CourseEnrollment(1, 0, false);
        assertEquals(1, course.getCapacity());
        assertNull(course.getStatus("unknown"));
        assertEquals(0, course.getFailedAttempts("unknown"));
        assertEquals(0, course.getLockedUntil("unknown"));
        assertThrows(IllegalArgumentException.class, () -> course.getPayableAmount("unknown"));
        assertThrows(NullPointerException.class, () -> course.register(null, 0));
        assertThrows(NullPointerException.class, () -> course.calculatePayableAmount(null));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("unknown", true, 0));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("unknown"));
    }

    @ParameterizedTest
    @CsvSource({"15, false", "16, true", "100, true", "101, false"})
    void ageBoundaries(int age, boolean valid) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        RegistrationResult result = course.register(new Participant("p", age, 0, false, true), 0);
        assertEquals(valid ? RegistrationResult.PAYMENT_REQUIRED : RegistrationResult.REJECTED, result);
        if (!valid) assertEquals(List.of("REJECTED:p:AGE_OUT_OF_RANGE"), course.getAuditLog());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void invalidScholarship(int percent) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        assertEquals(RegistrationResult.REJECTED, course.register(
                new ScholarshipParticipant("s", 20, 0, false, true, percent, false), 0));
        assertEquals(List.of("REJECTED:s:INVALID_SCHOLARSHIP"), course.getAuditLog());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100})
    void validScholarshipBoundaries(int percent) {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(
                new ScholarshipParticipant("s", 20, 0, false, true, percent, false), 0));
        assertEquals(100 - Math.max(5, percent), course.getPayableAmount("s"));
    }

    @Test
    void validationReasonsAndOrder() {
        CourseEnrollment course = new CourseEnrollment(10, 100, true);
        assertEquals(RegistrationResult.REJECTED, course.register(new Participant(" ", 15, -1, true, false), 0));
        assertEquals(RegistrationResult.REJECTED, course.register(new Participant("black", 20, 0, true, true), 0));
        assertEquals(RegistrationResult.REJECTED, course.register(new Participant("history", 20, -1, false, true), 0));
        assertEquals(RegistrationResult.REJECTED, course.register(new Participant("prereq", 20, 0, false, false), 0));
        assertEquals(List.of("REJECTED::EMPTY_ID", "REJECTED:black:BLACKLISTED", "REJECTED:history:INVALID_HISTORY", "REJECTED:prereq:PREREQUISITE"), course.getAuditLog());
        assertEquals(Status.REJECTED, course.getStatus("prereq"));
        assertEquals(0, course.getPayableAmount("prereq"));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(participant("prereq"), 1));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("prereq", true, 1));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("prereq"));
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(
                new ScholarshipParticipant("waived", 20, 0, false, false, 10, true), 0));
    }

    @Test
    void discountRulesAndIntegerRounding() {
        CourseEnrollment course = new CourseEnrollment(10, 101, false);
        assertEquals(96, course.calculatePayableAmount(new Participant("a", 20, 0, false, true)));
        assertEquals(86, course.calculatePayableAmount(new Participant("b", 20, 1, false, false)));
        assertEquals(76, course.calculatePayableAmount(new Participant("c", 30, 1, false, true)));
        assertEquals(86, course.calculatePayableAmount(new Participant("d", 31, 1, false, true)));
        assertEquals(51, course.calculatePayableAmount(new ScholarshipParticipant("e", 31, 1, false, true, 40, false)));
        assertEquals(0, course.calculatePayableAmount(new ScholarshipParticipant("f", 31, 1, false, true, 100, false)));
    }

    @Test
    void registrationCapacityFifoCancellationAndSnapshots() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(participant(" first "), 7));
        assertEquals(95, course.getPayableAmount("first"));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(participant("first"), 8));
        assertEquals(RegistrationResult.WAITLISTED, course.register(participant("second"), 8));
        assertEquals(RegistrationResult.WAITLISTED, course.register(participant("third"), 8));
        List<String> snapshot = course.getWaitlistSnapshot();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("x"));
        assertThrows(UnsupportedOperationException.class, () -> course.getAuditLog().add("x"));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("second", true, 9));
        assertEquals(CancelResult.CANCELLED, course.cancel("second"));
        assertEquals(List.of("second", "third"), snapshot);
        assertEquals(List.of("third"), course.getWaitlistSnapshot());
        assertEquals(PaymentResult.PAID, course.pay("first", true, 9));
        assertEquals(CancelResult.REFUNDED, course.cancel("first"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("third"));
        assertEquals(List.of(), course.getWaitlistSnapshot());
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("first"));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(participant("first"), 10));
        assertEquals(List.of("PAYMENT_REQUIRED:first:95:7", "WAITLISTED:second", "WAITLISTED:third", "CANCELLED:second", "PAYMENT_ACCEPTED:first", "REFUNDED:first", "PROMOTED:third"), course.getAuditLog());
    }

    @Test
    void pendingCancellationFreesCapacityWithoutPromotingWaitlist() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(participant("a"), 0);
        course.register(participant("b"), 0);
        assertEquals(CancelResult.CANCELLED, course.cancel("a"));
        assertEquals(Status.WAITLISTED, course.getStatus("b"));
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(participant("c"), 0));
    }

    @Test
    void paymentLockExpiryAndFailedAttemptReset() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(participant("a"), 0);
        assertEquals(PaymentResult.FAILED, course.pay("a", false, 1));
        assertEquals(PaymentResult.FAILED, course.pay("a", false, 2));
        assertEquals(PaymentResult.LOCKED, course.pay("a", false, 3));
        assertEquals(Status.LOCKED, course.getStatus("a"));
        assertEquals(3, course.getFailedAttempts("a"));
        assertEquals(18, course.getLockedUntil("a"));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("a"));
        assertEquals(PaymentResult.LOCKED, course.pay("a", true, 17));
        assertEquals(RegistrationResult.WAITLISTED, course.register(participant("b"), 17));
        assertEquals(PaymentResult.PAID, course.pay("a", true, 18));
        assertEquals(Status.ENROLLED, course.getStatus("a"));
        assertEquals(0, course.getFailedAttempts("a"));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("a", true, 19));
        assertTrue(course.getAuditLog().containsAll(List.of("LOCKED:a:18", "UNLOCKED:a", "PAYMENT_ACCEPTED:a")));
    }

    @Test
    void failedPaymentAtUnlockImmediatelyLocksAgain() {
        CourseEnrollment course = new CourseEnrollment(1, 0, false);
        course.register(participant("a"), 0);
        course.pay("a", false, 0);
        course.pay("a", false, 0);
        course.pay("a", false, 0);
        assertEquals(PaymentResult.LOCKED, course.pay("a", false, 15));
        assertEquals(4, course.getFailedAttempts("a"));
        assertEquals(30, course.getLockedUntil("a"));
    }
}
