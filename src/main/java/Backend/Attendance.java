package Backend;
import java.time.LocalDate;
public class Attendance {


    // Status ki allowed values (constants)
    public static final String PRESENT = "PRESENT";
    public static final String ABSENT  = "ABSENT";
    public static final String LEAVE   = "LEAVE";

    private final int attendanceId;
    private final int studentId;
    private final int classId;
    private final LocalDate date;
    private final String status;
    private final int markedByTeacherId;

    // DB se record padhte waqt (id maujood hai)
    public Attendance(int attendanceId, int studentId, int classId,
                      LocalDate date, String status, int markedByTeacherId) {
        this.attendanceId = attendanceId;
        this.studentId = studentId;
        this.classId = classId;
        this.date = date;
        this.status = status;
        this.markedByTeacherId = markedByTeacherId;
    }

    // Nayi attendance lagate waqt (id database khud banata hai)
    public Attendance(int studentId, int classId, LocalDate date,
                      String status, int markedByTeacherId) {
        this(0, studentId, classId, date, status, markedByTeacherId);
    }
    
    // Getters
    public int getAttendanceId() {
         return attendanceId; 
        }
    public int getStudentId() {
         return studentId; 
        }
    public int getClassId() { 
        return classId; 
    }
    public LocalDate getDate() { 
        return date;
    }
    public String getStatus() { 
        return status; 
    }
    public int getMarkedByTeacherId() {
         return markedByTeacherId; 
        }

    public boolean isPresent() { 
        return PRESENT.equals(status); 
    }

    public void display() {
        System.out.println("Attendance ID : " + attendanceId);
        System.out.println("Student ID    : " + studentId);
        System.out.println("Class ID      : " + classId);
        System.out.println("Date          : " + date);
        System.out.println("Status        : " + status);
        System.out.println("Marked By     : Teacher " + markedByTeacherId);
    }
} 

