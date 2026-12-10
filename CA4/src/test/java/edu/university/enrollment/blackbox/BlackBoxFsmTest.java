package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.CancelResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlackBoxFsmTest {

    private Participant validParticipant(String id) {
        return new Participant(id, 22, 0, false, true);
    }

    private Participant invalidParticipant(String id) {
        return new Participant(id, 10, 0, false, true);
    }

    // Covers T1 (No Record -> REJECTED) and terminal self-loops F2, F3, F4 on REJECTED
    @Test
    void transition_T1_and_RejectedTerminalForbiddenLoops() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        assertEquals(RegistrationResult.REJECTED, course.register(invalidParticipant("u1"), 0));
        assertEquals(Status.REJECTED, course.getStatus("u1"));

        // Forbidden transitions from REJECTED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u1"), 1));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("u1", true, 1));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("u1"));
        assertEquals(Status.REJECTED, course.getStatus("u1"));
    }

    // Covers F1 (No Record forbidden pay/cancel)
    @Test
    void transition_F1_noRecordForbiddenActions() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        assertNull(course.getStatus("ghost"));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("ghost", true, 0));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("ghost"));
    }

    // Covers T3 -> T7 -> T10 (empty waitlist) and terminal self-loops on CANCELLED & ENROLLED
    @Test
    void transitions_T3_T7_T10_emptyWaitlist_and_ForbiddenLoops() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // T3: No Record -> PENDING_PAYMENT
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, course.register(validParticipant("u1"), 5));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("u1"));
        // F2 on PENDING_PAYMENT
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u1"), 6));

        // T7: PENDING_PAYMENT -> ENROLLED
        assertEquals(PaymentResult.PAID, course.pay("u1", true, 6));
        assertEquals(Status.ENROLLED, course.getStatus("u1"));
        // F2 & F3 on ENROLLED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u1"), 7));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("u1", true, 7));

        // T10 (guard: waitlist.isEmpty()): ENROLLED -> CANCELLED
        assertEquals(CancelResult.REFUNDED, course.cancel("u1"));
        assertEquals(Status.CANCELLED, course.getStatus("u1"));
        assertEquals(List.of("PAYMENT_REQUIRED:u1:95:5", "PAYMENT_ACCEPTED:u1", "REFUNDED:u1"), course.getAuditLog());

        // F2, F3, F4 on CANCELLED terminal state
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u1"), 8));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("u1", true, 8));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("u1"));
    }

    // Covers T3 -> T6 (PENDING_PAYMENT -> CANCELLED without promoting waitlist)
    @Test
    void transition_T6_pendingCancellationDoesNotPromoteWaitlist() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0); // T3 -> PENDING_PAYMENT
        course.register(validParticipant("u2"), 0); // T2 -> WAITLISTED

        // T6: PENDING_PAYMENT -> CANCELLED
        assertEquals(CancelResult.CANCELLED, course.cancel("u1"));
        assertEquals(Status.CANCELLED, course.getStatus("u1"));
        assertEquals(Status.WAITLISTED, course.getStatus("u2"));
    }

    // Covers T2 -> T5 and F3 on WAITLISTED
    @Test
    void transitions_T2_T5_waitlistedCancellationAndForbiddenPay() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0);
        assertEquals(RegistrationResult.WAITLISTED, course.register(validParticipant("u2"), 0));
        assertEquals(Status.WAITLISTED, course.getStatus("u2"));

        // F3 on WAITLISTED
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("u2", true, 1));
        // F2 on WAITLISTED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u2"), 1));

        // T5: WAITLISTED -> CANCELLED
        assertEquals(CancelResult.CANCELLED, course.cancel("u2"));
        assertEquals(Status.CANCELLED, course.getStatus("u2"));
        assertTrue(course.getWaitlistSnapshot().isEmpty());
    }

    // Covers T11, T8, T12, F2/F4 on LOCKED
    @Test
    void transitions_T11_T8_T12_and_LockedForbiddenActions() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0);

        // T11 (self-loop on PENDING_PAYMENT)
        assertEquals(PaymentResult.FAILED, course.pay("u1", false, 1));
        assertEquals(PaymentResult.FAILED, course.pay("u1", false, 2));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("u1"));

        // T8 (PENDING_PAYMENT -> LOCKED)
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 3));
        assertEquals(Status.LOCKED, course.getStatus("u1"));

        // F2 & F4 on LOCKED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(validParticipant("u1"), 4));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("u1"));

        // T12 (self-loop while now < lockedUntil)
        assertEquals(PaymentResult.LOCKED, course.pay("u1", true, 17));
        assertEquals(Status.LOCKED, course.getStatus("u1"));
    }

    // Critical Transition Pair 1 (TP1): T8 -> T13
    @Test
    void transitionPair_T8_to_T13_reLockImmediatelyOnFailAfterExpiry() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0);
        course.pay("u1", false, 1);
        course.pay("u1", false, 2);

        // T8: 3rd failure transitions to LOCKED until minute 18
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 3));
        assertEquals(Status.LOCKED, course.getStatus("u1"));

        // T13: at minute 18 (expired), unlock occurs (UNLOCKED) but failedAttempts remains 3, so failure re-locks immediately
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 18));
        assertEquals(Status.LOCKED, course.getStatus("u1"));
        assertEquals(4, course.getFailedAttempts("u1"));
        assertEquals(33, course.getLockedUntil("u1"));
        assertTrue(course.getAuditLog().contains("UNLOCKED:u1"));
    }

    // Critical Transition Pair 2 (TP2): T10 -> T4
    @Test
    void transitionPair_T10_to_T4_refundPromotesHeadOfWaitlistFifo() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0); // T3 -> PENDING_PAYMENT
        course.register(validParticipant("u2"), 0); // T2 -> WAITLISTED (head)
        course.register(validParticipant("u3"), 0); // T2 -> WAITLISTED (tail)
        course.pay("u1", true, 1);                  // T7 -> ENROLLED

        // T10 on u1 triggers T4 on u2
        assertEquals(CancelResult.REFUNDED, course.cancel("u1"));
        assertEquals(Status.CANCELLED, course.getStatus("u1"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("u2"));
        assertEquals(Status.WAITLISTED, course.getStatus("u3"));
        assertEquals(List.of("u3"), course.getWaitlistSnapshot());
        assertTrue(course.getAuditLog().containsAll(List.of("REFUNDED:u1", "PROMOTED:u2")));
    }

    // Critical Transition Pair 3 (TP3): T8 -> T9 -> T10
    @Test
    void transitionPair_T8_to_T9_to_T10_recoverFromLockEnrollAndRefund() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(validParticipant("u1"), 0);
        course.pay("u1", false, 1);
        course.pay("u1", false, 2);

        // T8: lock at minute 3 -> lockedUntil = 18
        assertEquals(PaymentResult.LOCKED, course.pay("u1", false, 3));

        // T9: recover after lock expiry via valid payment -> ENROLLED and failedAttempts reset to 0
        assertEquals(PaymentResult.PAID, course.pay("u1", true, 18));
        assertEquals(Status.ENROLLED, course.getStatus("u1"));
        assertEquals(0, course.getFailedAttempts("u1"));

        // T10: cancel recovered enrollment -> REFUNDED
        assertEquals(CancelResult.REFUNDED, course.cancel("u1"));
        assertEquals(Status.CANCELLED, course.getStatus("u1"));
    }
}