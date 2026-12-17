package Backend;
import java.time.LocalDate;

public class StudentAttendance extends Attendance {
    private int studentId;
    private int classId;
    private int markedByTeacherId;

    public StudentAttendance(int attendanceId, int studentId, int classId,
                             LocalDate attendanceDate, String status, int markedByTeacherId) {
        super(attendanceId, attendanceDate, status);
        this.studentId = studentId;
        this.classId = classId;
        this.markedByTeacherId = markedByTeacherId;
    }

    public int getStudentId() {
        return studentId;
    }

    public int getClassId() {
        return classId;
    }

    public int getMarkedByTeacherId() {
        return markedByTeacherId;
    }

    @Override
    public void display() {
        super.display();
        System.out.println("Student ID    : " + studentId);
        System.out.println("Class ID      : " + classId);
        System.out.println("Marked By     : Teacher " + markedByTeacherId);
    }
}
