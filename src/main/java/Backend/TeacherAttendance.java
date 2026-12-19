package Backend;
import java.time.LocalDate;

public class TeacherAttendance extends Attendance {
    private int teacherId;
    private int adminId;   // jis admin ne attendance mark ki

    public TeacherAttendance(int attendanceId, int teacherId,
                             LocalDate attendanceDate, String status, int adminId) {
        super(attendanceId, attendanceDate, status);
        this.teacherId = teacherId;
        this.adminId = adminId;
    }

    public int getTeacherId() {
        return teacherId;
    }

    public int getAdminId() {
        return adminId;
    }

    @Override
    public void display() {
        super.display();
        System.out.println("Teacher ID    : " + teacherId);
        System.out.println("Marked By     : Admin " + adminId);
    }
}
