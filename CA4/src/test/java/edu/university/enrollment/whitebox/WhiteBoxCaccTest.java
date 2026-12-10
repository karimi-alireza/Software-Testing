package edu.university.enrollment.whitebox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WhiteBoxCaccTest {

    // Major Clause c1: completedCourses > 0 (with c2=T, c3=T, c4=F)
    @Test
    void cacc_clause1_completedCourses() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // c1 = True -> Predicate = True -> 15% base + 10% loyalty = 25% discount (payable = 75)
        Participant c1True = new Participant("u1", 25, 1, false, true);
        assertEquals(75, course.calculatePayableAmount(c1True));

        // c1 = False -> Predicate = False -> 5% base + 0% loyalty = 5% discount (payable = 95)
        Participant c1False = new Participant("u2", 25, 0, false, true);
        assertEquals(95, course.calculatePayableAmount(c1False));
    }

    // Major Clause c2: hasPassedPlacementTest() (with c1=T, c3=T, c4=F)
    @Test
    void cacc_clause2_placementTestPassed() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // c2 = True -> Predicate = True -> 15% base + 10% loyalty = 25% discount (payable = 75)
        Participant c2True = new Participant("u1", 25, 1, false, true);
        assertEquals(75, course.calculatePayableAmount(c2True));

        // c2 = False -> Predicate = False -> 15% base + 0% loyalty = 15% discount (payable = 85)
        Participant c2False = new Participant("u2", 25, 1, false, false);
        assertEquals(85, course.calculatePayableAmount(c2False));
    }

    // Major Clause c3: age <= 30 (with c1=T, c2=T, c4=F)
    @Test
    void cacc_clause3_ageAtMost30() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // c3 = True (age=30) -> Predicate = True -> 15% base + 10% loyalty = 25% discount (payable = 75)
        Participant c3True = new Participant("u1", 30, 1, false, true);
        assertEquals(75, course.calculatePayableAmount(c3True));

        // c3 = False (age=31) -> Predicate = False -> 15% base + 0% loyalty = 15% discount (payable = 85)
        Participant c3False = new Participant("u2", 31, 1, false, true);
        assertEquals(85, course.calculatePayableAmount(c3False));
    }

    // Major Clause c4: instanceof ScholarshipParticipant (with c1=T, c2=T, c3=F)
    // Uses scholarshipPercent=10 (< 25%) so loyalty (+10%) is NOT masked by scholarship discount
    @Test
    void cacc_clause4_scholarshipInstance() {
        CourseEnrollment course = new CourseEnrollment(1, 100, false);

        // c4 = True (ScholarshipParticipant, age=31, sch=10%) -> Predicate = True -> 15% + 10% = 25% (payable = 75)
        Participant c4True = new ScholarshipParticipant("s1", 31, 1, false, true, 10, false);
        assertEquals(75, course.calculatePayableAmount(c4True));

        // c4 = False (Regular Participant, age=31) -> Predicate = False -> 15% + 0% = 15% (payable = 85)
        Participant c4False = new Participant("u1", 31, 1, false, true);
        assertEquals(85, course.calculatePayableAmount(c4False));
    }
}