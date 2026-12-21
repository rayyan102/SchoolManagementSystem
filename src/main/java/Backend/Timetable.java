package Backend;
public class Timetable {

    private int timetableId;
    private int classId;
    private int subjectId;
    private int teacherId;
    private String dayOfWeek;
    private String startTime;
    private String endTime;

    // Constructor
    public Timetable(int timetableId, int classId, int subjectId,
                     int teacherId, String dayOfWeek,
                     String startTime, String endTime) {

        this.timetableId = timetableId;
        this.classId = classId;
        this.subjectId = subjectId;
        this.teacherId = teacherId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters
    public int getTimetableId() {
        return timetableId;
    }

    public int getClassId() {
        return classId;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public int getTeacherId() {
        return teacherId;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    // Display
    public void display() {

        System.out.println("Timetable ID : " + timetableId);
        System.out.println("Class ID     : " + classId);
        System.out.println("Subject ID   : " + subjectId);
        System.out.println("Teacher ID   : " + teacherId);
        System.out.println("Day          : " + dayOfWeek);
        System.out.println("Start Time   : " + startTime);
        System.out.println("End Time     : " + endTime);
    }
}
