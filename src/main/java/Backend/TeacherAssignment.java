package Backend;

public class TeacherAssignment {
    // Private attributes
    private int assignmentId;
    private int teacherId;
    private int classId;
    private int subjectId;

    // Constructor
    public TeacherAssignment(int assignmentId, int teacherId, int classId, int subjectId) {
        this.assignmentId = assignmentId;
        this.teacherId = teacherId;
        this.classId = classId;
        this.subjectId = subjectId;
    }

    // Getters
    public int getAssignmentId() {
        return assignmentId;
    }

    public int getTeacherId() {
        return teacherId;
    }

    public int getClassId() {
        return classId;
    }

    public int getSubjectId() {
        return subjectId;
    }

    // Display
    public void display() {
        System.out.println("Assignment ID : " + assignmentId);
        System.out.println("Teacher ID    : " + teacherId);
        System.out.println("Class ID      : " + classId);
        System.out.println("Subject ID    : " + subjectId);
    }
}
