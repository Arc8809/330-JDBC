// E-Sports Management System
// ISTE-330
// Fall 2026
// Group 3

/*
Agrawal, Anuj
Cardenas, Anderson
Mcternan, Colm
Patton, Destiny
Weil, Dan
*/

public class ESMSPresentationGroup3 {
   ESMSDatalayerGroup3 db;

   public ESMSPresentationGroup3() {
      System.out.println("Connecting to Database...");

      System.out.print("Enter username [root]: ");
      String userName = GetInput.readLine().trim(); 
      if (userName.isEmpty()) {
         userName = "root";
      }
      System.out.print("Enter password [student]: ");
      String password = GetInput.readLine().trim();
      if (password.isEmpty()) {
         password = "student";
      }
      System.out.print("Enter database [ESMS]: ");
      String database = GetInput.readLine().trim();
      if (database.isEmpty()) {
         database = "ESMS";
      } 

      db = new ESMSDatalayerGroup3(userName, password, database);
      
      if (db.connect()) {
         runMenu();
      }
   }

   public void runMenu() {
      int choice = 0;
      do {
         System.out.println("\n--- Esports Auth Menu ---");
         System.out.println("[1] Create User");
         System.out.println("[2] Login");
         System.out.println("[3] Change Password");
         System.out.println("[4] Exit");
         System.out.print("Enter choice: ");
         choice = GetInput.readLineInt();

         switch (choice) {
            case 1:
               System.out.print("Enter UserType (Director/Coach/Player): ");
               String type = GetInput.readLine().trim();
               System.out.print("Enter First Name: ");
               String fName = GetInput.readLine().trim();
               System.out.print("Enter Last Name: ");
               String lName = GetInput.readLine().trim();
               System.out.print("Enter Username: ");
               String uName = GetInput.readLine().trim();
               System.out.print("Enter Password: ");
               String pass = GetInput.readLine().trim();

               if (db.createUser(type, fName, lName, uName, pass)) {
                  System.out.println("User created successfully!");
               }
               break;

            case 2:
               System.out.print("Enter Username: ");
               String loginUser = GetInput.readLine().trim();
               System.out.print("Enter Password: ");
               String loginPass = GetInput.readLine().trim();

               db.authenticateUser(loginUser, loginPass);
               break;

            case 3:
               System.out.print("Enter Username: ");
               String targetUser = GetInput.readLine().trim();
               System.out.print("Enter Current Password: ");
               String oldPass = GetInput.readLine().trim();
               System.out.print("Enter New Password: ");
               String newPass = GetInput.readLine().trim();

               db.changePassword(targetUser, oldPass, newPass);
               break;

            case 4:
               db.close();
               break;

            default:
               System.out.println("Invalid choice. Try again.");
         }
      } while (choice != 4);
   }

   public static void main(String[] args) {
      new ESMSPresentationGroup3();
   }
}
