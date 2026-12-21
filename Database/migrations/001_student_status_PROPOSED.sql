-- ============================================================================
-- PROPOSED SCHEMA CHANGE - NOT APPLIED - WAITING FOR YOUR APPROVAL
-- ============================================================================
-- Purpose : lets the Admin "remove" a student who already has attendance,
--           results or fee records, without deleting that history
--           (the ERD already contains student.status; the live table does not).
-- Impact  : adds ONE column. Existing students become ACTIVE automatically.
--           No other table is touched. Nothing in the current application
--           breaks if you do NOT run it (see "Remaining work" in CHANGELOG.md).
-- After approval the Java code needs a small follow-up change:
--           - StudentDAO.removeStudent: set status = 'LEFT' instead of refusing
--           - student lists: show ACTIVE students only
--           - login: block students whose status is LEFT
-- Rollback: ALTER TABLE student DROP COLUMN status;
-- ============================================================================

ALTER TABLE student ADD (
    status VARCHAR2(10) DEFAULT 'ACTIVE' NOT NULL
           CONSTRAINT chk_student_status CHECK (status IN ('ACTIVE','LEFT'))
);
