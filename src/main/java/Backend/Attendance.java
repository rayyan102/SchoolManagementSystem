package Backend;
import java.time.LocalDate;

public abstract class Attendance {
    // Private attributes (dono tables mein common)
    private int attendanceId;
    private LocalDate attendanceDate;
    private String status;   // P, A ya L

    // Constructor
    public Attendance(int attendanceId, LocalDate attendanceDate, String status) {
        this.attendanceId = attendanceId;
        this.attendanceDate = attendanceDate;
        this.status = status;
    }

    // Getters
    public int getAttendanceId() {
        return attendanceId;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public String getStatus() {
        return status;
    }

    // Display
    public void display() {
        System.out.println("Attendance ID : " + attendanceId);
        System.out.println("Date          : " + attendanceDate);
        System.out.println("Status        : " + status);
    }
}
