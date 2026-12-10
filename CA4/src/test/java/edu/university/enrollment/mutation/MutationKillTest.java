package edu.university.enrollment.mutation;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.CancelResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.Participant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MutationKillTest {

    // Kills VoidMethodCallMutator at line 121: audit("PAYMENT_FAILED:...")
    @Test
    void killLine121_paymentFailedAuditLogMustBeRecorded() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);
        course.register(new Participant("u1", 22, 0, false, true), 10);

        assertEquals(PaymentResult.FAILED, course.pay("u1", false, 11));
        assertEquals(List.of("PAYMENT_REQUIRED:u1:95:10", "PAYMENT_FAILED:u1:1"), course.getAuditLog());
    }

    // Kills RemoveConditionalMutator_EQUAL_IF at line 158 inside activeEnrollmentCount():
    // Ensures CANCELLED (and REJECTED) records are NOT counted as active seats.
    @Test
    void killLine158_cancelledRecordDoesNotConsumeActiveCapacity() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // Register u1 (takes the 1 seat) and then cancel it -> status becomes CANCELLED
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                course.register(new Participant("u1", 22, 0, false, true), 0));
        assertEquals(CancelResult.CANCELLED, course.cancel("u1"));

        // Capacity is 1; since u1 is CANCELLED, u2 must get PAYMENT_REQUIRED (not WAITLISTED)
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                course.register(new Participant("u2", 22, 0, false, true), 1));
    }

    // Kills RemoveConditionalMutator_EQUAL_IF at line 158 (record.status == Status.ENROLLED -> false):
    // Ensures an ENROLLED participant still occupies an active seat against course capacity.
    @Test
    void killLine158_enrolledParticipantConsumesActiveCapacity() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                course.register(new Participant("u1", 22, 0, false, true), 0));
        assertEquals(PaymentResult.PAID, course.pay("u1", true, 1));

        // Capacity is 1 and u1 is ENROLLED; u2 must be placed on WAITLISTED
        assertEquals(RegistrationResult.WAITLISTED,
                course.register(new Participant("u2", 22, 0, false, true), 2));
    }
}