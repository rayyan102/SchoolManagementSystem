
package Backend;

public class Student {

    private int studentId;
    private String fullName;
    private String[] Gender = {"Male"};
    private String dob;
    private String admissionDate;
    private String className;
    private int classId;
    private String email;

    // Existing constructor
    public Student(int s_id, String name, String[] Gender, String dob, String a_date) {
        this.studentId = s_id;
        this.fullName = name;
        this.dob = dob;
        this.admissionDate = a_date;
        this.Gender = Gender;
        this.className = "—";
    }

    // New constructor with class name
    public Student(int s_id, String name, String[] Gender,
                   String dob, String a_date, String className) {

        this.studentId = s_id;
        this.fullName = name;
        this.Gender = Gender;
        this.dob = dob;
        this.admissionDate = a_date;
        this.className = className;
    }

    // New constructor with class name and class id (read from the database)
    public Student(int s_id, String name, String[] Gender,
                   String dob, String a_date, String className, int classId) {

        this.studentId = s_id;
        this.fullName = name;
        this.Gender = Gender;
        this.dob = dob;
        this.admissionDate = a_date;
        this.className = className;
        this.classId = classId;
    }

    // Constructor used by the admin list (class and login email from the database)
    public Student(int s_id, String name, String[] Gender,
                   String dob, String a_date, String className, int classId,
                   String email) {

        this(s_id, name, Gender, dob, a_date, className, classId);
        this.email = email;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public String[] getGender() {
        return Gender;
    }

    public String getDob() {
        return dob;
    }

    public String getAdmissionDate() {
        return admissionDate;
    }

    public String getClassName() {
        return className;
    }

    public int getClassId() {
        return classId;
    }

    public String getEmail() {
        return email;
    }
    public void displayStudent() {
    System.out.println("Student ID: " + studentId);
    System.out.println("Student Name: " + fullName);
    System.out.println("Gender: " + Gender[0]);
    System.out.println("Date of Birth: " + dob);
    System.out.println("Admission Date: " + admissionDate);
    System.out.println("Class: " + className);
}
}
