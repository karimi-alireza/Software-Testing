package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParticipantTest {
    @Test
    void participantFieldsAndRules() {
        Participant participant = new Participant("  id  ", 20, 1, true, false);
        assertEquals("id", participant.getId());
        assertEquals(20, participant.getAge());
        assertEquals(1, participant.getCompletedCourses());
        assertTrue(participant.isBlacklisted());
        assertFalse(participant.hasPassedPlacementTest());
        assertEquals(15, participant.getMaximumDiscountPercent());
        assertTrue(participant.satisfiesCoursePrerequisite(false));
        assertFalse(participant.satisfiesCoursePrerequisite(true));
        assertEquals(5, new Participant("a", 20, 0, false, true).getMaximumDiscountPercent());
        assertTrue(new Participant("a", 20, 0, false, true).satisfiesCoursePrerequisite(true));
        assertThrows(NullPointerException.class, () -> new Participant(null, 20, 0, false, false));
    }

    @Test
    void scholarshipOverridesDiscountAndPrerequisite() {
        ScholarshipParticipant scholarship = new ScholarshipParticipant("s", 20, 1, false, false, 40, true);
        assertEquals(40, scholarship.getScholarshipPercent());
        assertTrue(scholarship.hasPrerequisiteWaiver());
        assertEquals(40, scholarship.getMaximumDiscountPercent());
        assertTrue(scholarship.satisfiesCoursePrerequisite(true));
        ScholarshipParticipant smaller = new ScholarshipParticipant("s", 20, 1, false, false, 10, false);
        assertEquals(15, smaller.getMaximumDiscountPercent());
        assertFalse(smaller.hasPrerequisiteWaiver());
        assertFalse(smaller.satisfiesCoursePrerequisite(true));
    }
}
