package Backend;

public class Subject {

    private int subjectId;
    private String subjectName;

    // Constructor
    public Subject(int subjectId, String subjectName) {
        this.subjectId = subjectId;
        this.subjectName = subjectName;
    }

    // Getters

    public int getSubjectId() {
        return subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    // Display

    public void display() {
        System.out.println("Subject ID   : " + subjectId);
        System.out.println("Subject Name : " + subjectName);
    }
}
