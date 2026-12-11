package Backend;

import java.util.List;
import java.util.Scanner;

public class AdminDashboard {

    private Admin admin;
    private StudentDAO studentDAO = new StudentDAO(); 
    private Scanner sc = new Scanner(System.in);

    // Constructor
    public AdminDashboard(Admin admin) {
        this.admin = admin;
    }

    // Dashboard menu
    public void showDashboard() {

        System.out.println("\n================================");
        System.out.println("       AHSS ADMIN DASHBOARD");
        System.out.println("================================");

        System.out.println("Welcome, " + admin.getFullName());
        System.out.println("Admin ID: " + admin.getAdminId());

        System.out.println("\n1. Add Student");
        System.out.println("2. Remove Student");
        System.out.println("3. View All Students");
        System.out.println("4. Add Teacher");
        System.out.println("5. Remove Teacher");
        System.out.println("6. View All Teachers");
        System.out.println("7. Manage Classes");
        System.out.println("8. Mark Teacher Attendance");
        System.out.println("9. Logout");

        boolean running = true;

        while (running) {

          System.out.print("Enter your choice: ");

          int choice = sc.nextInt();
          sc.nextLine();

          switch (choice) {

            case 1:
    System.out.println("\n===== ADD STUDENT =====");

    System.out.print("Enter Student Name: ");
    String name = sc.nextLine();

    System.out.print("Enter Student Email: ");
    String email = sc.nextLine();

    System.out.print("Enter Student Password: ");
    String password = sc.nextLine();

    System.out.print("Enter Gender (Male/Female): ");
    String gender = sc.nextLine();

    System.out.print("Enter Date of Birth (YYYY-MM-DD): ");
    String dob = sc.nextLine();

    // System.out.print("Enter Admission Date (YYYY-MM-DD): ");
    // String admissionDate = sc.nextLine();

    System.out.print("Enter Class ID: ");
    int classId = sc.nextInt();
    sc.nextLine();
            boolean result = studentDAO.registerStudent(
              name,
              gender,
              dob,
              classId,
              email,
              password
          );

          if (result) {
             System.out.println("Student Added Successfully!");
          } else {
              System.out.println("Unable to Add Student!");
          }
    break;

            case 2:
              System.out.println("Remove Student Selected");
              break;

            case 3:

        System.out.println("\n===== ALL STUDENTS =====");

        List<Student> students = studentDAO.getAllStudents();

        if (students.isEmpty()) {
          System.out.println("No Students Found!");
                                }
        else {

          for (Student student : students) {
              student.displayStudent();
              System.out.println("-------------------------");
                                    }

              }

        break;

            case 4:
              System.out.println("Add Teacher Selected");
              break;

            case 5:
              System.out.println("Remove Teacher Selected");
              break;

            case 6:
              System.out.println("View All Teachers Selected");
              break;

            case 7:
              System.out.println("Manage Classes Selected");
              break;

            case 8:
              System.out.println("Mark Teacher Attendance Selected");
              break;

            case 9:
              running = false;
              System.out.println("Logging Out...");
              break;

            default:
              System.out.println("Invalid Choice!");
}
        }
    }
}