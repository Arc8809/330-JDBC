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

import java.math.BigInteger;
import java.security.MessageDigest;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.Objects;


public class ESMSDatalayerGroup3 {

   private Connection conn;
   private PreparedStatement pstmt;
   private ResultSet rs;
   private String user;
   private String password;
   private String database;
   private String userType;
   private int userID;
   private int roleID;

   final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";

   public ESMSDatalayerGroup3(String user, String password, String database) {
      this.user = user;
      this.password = password;
      this.database = database;
   }

   public boolean connect() {
      conn = null;
      String url = "jdbc:mysql://localhost/";
      url = url + database + "?serverTimezone=UTC";
      try {
         Class.forName(DEFAULT_DRIVER);
         conn = DriverManager.getConnection(url, user, password);
         System.out.println("\nConnection to Database successful!\n");
      } catch (ClassNotFoundException ex) {
         System.out.println("\nError, failed to connect to Database.");
         System.out.println("Error Type: " + ex);
         return false;
      } catch (SQLException e) {
         System.out.println("\nError, failed to connect to Database.");
         System.out.println("Error Type: " + e);
         return false;
      }
      return (conn != null);
   }//connect

   public boolean close() {
      try {
         if (rs != null) rs.close();
         if (pstmt != null) pstmt.close();
         if (conn != null) {
            conn.close();
            System.out.println("\nConnection to Database closed.\n");
            return true;
         } else {
            return false;
         }
      } catch (SQLException sqle) {
         System.out.println("\nError, failed to close Database connection.\n");
         System.out.println("Error Type: " + sqle);
         return false;
      }
   }//close


   //
   //~~~~~~~~~~~~~~~~~~~~ password encryption ~~~~~~~~~~~~~~~~~~~~
   //
   // Converts plain-text password into a 40-character SHA-1 hex string
   public String encrypt(String inputPass) {
      String hashedPass = "";
      try {
         MessageDigest md = MessageDigest.getInstance("SHA-1");
         byte[] messageDigest = md.digest(inputPass.getBytes("UTF-8"));
         BigInteger number = new BigInteger(1, messageDigest);
         hashedPass = String.format("%040x", number);
      } catch (Exception e) {
         System.out.println("Error hashing password: " + e.getMessage());
      }
      return hashedPass;
   }

   // Create a new user in UserAccount (with hashed password) and their ERD role table
   public boolean createUser(String userType, String firstName, String lastName, String username, String rawPassword) {
      String hashedPassword = encrypt(rawPassword);
      String sql = "INSERT INTO UserAccount (UserType, FirstName, LastName, Username, Password) VALUES (?, ?, ?, ?, ?)";
      try {
         pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
         pstmt.setString(1, userType);
         pstmt.setString(2, firstName);
         pstmt.setString(3, lastName);
         pstmt.setString(4, username);
         pstmt.setString(5, hashedPassword);
         int rows = pstmt.executeUpdate();

         if (rows > 0) {
            rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
               int newUserId = rs.getInt(1);
               insertRoleRecord(userType, newUserId);
            }
            return true;
         }
         return false;
      } catch (SQLException sqle) {
         System.out.println("\nError creating user.");
         System.out.println("Error Type: " + sqle);
         return false;
      }
   }

   // Helper method to insert User_ID into Players, Coaches, or Directors
   private void insertRoleRecord(String userType, int userId) throws SQLException {
      String roleSql = "";
      if (userType.equalsIgnoreCase("Player")) {
         roleSql = "INSERT INTO Players (User_ID) VALUES (?)";
      } else if (userType.equalsIgnoreCase("Coach")) {
         roleSql = "INSERT INTO Coaches (User_ID) VALUES (?)";
      } else if (userType.equalsIgnoreCase("Director")) {
         roleSql = "INSERT INTO Directors (User_ID) VALUES (?)";
      }

      if (!roleSql.isEmpty()) {
         PreparedStatement roleStmt = conn.prepareStatement(roleSql);
         roleStmt.setInt(1, userId);
         roleStmt.executeUpdate();
         roleStmt.close();
      }
   }

   // Authenticate user login by comparing the SHA-1 hash of input against UserAccount
   public boolean authenticateUser(String username, String rawPassword) {
      String hashedPassword = encrypt(rawPassword);
      String sql = "SELECT User_ID, UserType, FirstName, LastName FROM UserAccount WHERE Username = ? AND Password = ?";
      try {
         pstmt = conn.prepareStatement(sql);
         pstmt.setString(1, username);
         pstmt.setString(2, hashedPassword);
         rs = pstmt.executeQuery();

         if (rs.next()) {
            System.out.println("Login Successful! Welcome " + rs.getString("FirstName") + " " + rs.getString("LastName") + " (" + rs.getString("UserType") + ")\n\n");
             userID = rs.getInt("User_ID");
             // run the user type's menu
             switch(rs.getString("UserType")) {
                 case "Player":
                     userType = "Player";
                     getPlayerID();
                     runMenuP();
                     break;
                 case "Coach":
                     userType = "Coach";
                     getCoachID();
                     runMenuC();
                     break;
                 case "Director":
                     userType = "Director";
                     getDirectorID();
                     runMenuD();
                     break;
             }//switch
            return true;
         } else {
            System.out.println("Login Failed: Invalid username or password.");
            return false;
         }
      } catch (SQLException sqle) {
         System.out.println("\nError authenticating user.");
         System.out.println("Error Type: " + sqle);
         return false;
      }
   }

   // Allow users to change their password after verifying their current password hash
   public boolean changePassword(String username, String oldPass, String newPass) {
      String oldHash = encrypt(oldPass);
      String newHash = encrypt(newPass);
      String sql = "UPDATE UserAccount SET Password = ? WHERE Username = ? AND Password = ?";
      try {
         pstmt = conn.prepareStatement(sql);
         pstmt.setString(1, newHash);
         pstmt.setString(2, username);
         pstmt.setString(3, oldHash);
         int rows = pstmt.executeUpdate();

         if (rows > 0) {
            System.out.println("Password changed successfully!");
            return true;
         } else {
            System.out.println("Could not change password. Check your username or old password.");
            return false;
         }
      } catch (SQLException sqle) {
         System.out.println("\nError changing password.");
         System.out.println("Error Type: " + sqle);
         return false;
      }
   }


   //
   //~~~~~~~~~~~~~~~~~~~~ each account type's menu ~~~~~~~~~~~~~~~~~~~~
   //
   public void runMenuP(){
       //player menu
       Boolean stillRunning = true;

       while(stillRunning) {
            System.out.println("--- Main Menu ---");
            System.out.println("[1] My profile");
            System.out.println("[2] Find a team");
            System.out.println("[3] Game schedule");
            System.out.println("[4] Log out");
            String userInput = GetInput.readLine();

            switch(userInput.toLowerCase()) {
                case "1":
                case "[1]":
                case "profile":
                    myPlayerProfile();
                    System.out.println("");
                    break;
                case "2":
                case "[2]":
                case "find":
                    teamSearch();
                    System.out.println("");
                    break;
                case "3":
                case "[3]":
                case "schedule":
                    gameSchedule();
                    System.out.println("");
                    break;
                case "4":
                case "[4]":
                case "logout":
                    System.out.println("\nGoodbye!");
                    stillRunning = false;
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
            System.out.println("");
        }//while loop
   }//playermenu

   public void runMenuC(){
           //coach menu
           Boolean stillRunning = true;

           while(stillRunning) {
                System.out.println("--- Main Menu ---");
                System.out.println("[1] My profile");
                System.out.println("[2] Create a team");
                System.out.println("[3] Find a tournament");
                System.out.println("[4] Game schedule");
                System.out.println("[5] Log out");
                String userInput = GetInput.readLine();

                switch(userInput.toLowerCase()) {
                    case "1":
                    case "[1]":
                    case "profile":
                        myCoachProfile();
                        System.out.println("");
                        break;
                    case "2":
                    case "[2]":
                    case "create":
                        createTeam();
                        System.out.println("");
                        break;
                    case "3":
                    case "[3]":
                    case "find":
                        tournamentSearch();
                        System.out.println("");
                        break;
                    case "4":
                    case "[4]":
                    case "schedule":
                        gameSchedule();
                        System.out.println("");
                        break;
                    case "5":
                    case "[5]":
                    case "logout":
                        System.out.println("\nGoodbye!");
                        stillRunning = false;
                        break;
                    default:
                        System.out.println("User input not recognized. Please try again.");
                }//switch
                System.out.println("");
            }//while
   }//coach menu

   public void runMenuD(){
           //director menu
           Boolean stillRunning = true;

           while(stillRunning) {
                System.out.println("--- Main Menu ---");
                System.out.println("[1] My profile");
                System.out.println("[2] Create a tournament");
                System.out.println("[3] Tournament news");
                System.out.println("[4] See teams with pending registration");
                System.out.println("[5] Manage tournaments");
                System.out.println("[6] Log out");
                String userInput = GetInput.readLine();

                switch(userInput.toLowerCase()) {
                    case "1":
                    case "[1]":
                    case "profile":
                        myDirectorProfile();
                        System.out.println("");
                        break;
                    case "2":
                    case "[2]":
                    case "create":
                        createTournament();
                        System.out.println("");
                        break;
                    case "3":
                    case "[3]":
                    case "recent":
                        recentGamesTD();
                        System.out.println("");
                        break;
                    case "4":
                    case "[4]":
                    case "pending":
                        pendingTeams();
                        break;
                    case "5":
                    case "[5]":
                    case "manage":
                        addMatchToTournament();
                        break;
                    case "6":
                    case "[6]":
                    case "logout":
                        System.out.println("\nGoodbye!");
                        stillRunning = false;
                        break;
                    default:
                        System.out.println("User input not recognized. Please try again.");
                }//switch
                System.out.println("");
            }//while
   }//director menu


   //
   //~~~~~~~~~~~~~~~~~~~~ personal profiles ~~~~~~~~~~~~~~~~~~~~
   //
   public void editPersonalData() {
      boolean editing = true;

      while (editing) {
         System.out.println("\n--- Edit Personal Information ---");
         System.out.println("[1] Update First Name");
         System.out.println("[2] Update Last Name");
         System.out.println("[3] Update Username");
         System.out.println("[4] Back to Profile");
         System.out.print("Enter choice: ");
         String choice = GetInput.readLine().trim();

         String column = "";
         String newValue = "";

         switch (choice.toLowerCase()) {
            case "1":
            case "[1]":
               column = "FirstName";
               System.out.print("Enter new First Name: ");
               newValue = GetInput.readLine().trim();
               break;
            case "2":
            case "[2]":
               column = "LastName";
               System.out.print("Enter new Last Name: ");
               newValue = GetInput.readLine().trim();
               break;
            case "3":
            case "[3]":
               column = "Username";
               System.out.print("Enter new Username: ");
               newValue = GetInput.readLine().trim();
               break;
            case "4":
            case "[4]":
               editing = false;
               continue;
            default:
               System.out.println("User input not recognized. Please try again.");
               continue;
         }

         if (newValue.isEmpty()) {
            System.out.println("Value cannot be empty. Update cancelled.");
            continue;
         }

         try {
            String sql = "UPDATE UserAccount SET " + column + " = ? WHERE User_ID = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, newValue);
            stmt.setInt(2, userID);
            int rows = stmt.executeUpdate();
            stmt.close();

            if (rows > 0) {
               System.out.println(column + " updated successfully!");
               userProfile(userID); // Refresh displayed profile info
            }
         } catch (SQLIntegrityConstraintViolationException dup) {
            System.out.println("That username is already taken. Please choose another.");
         } catch (SQLException e) {
            System.out.println("Error updating personal data: " + e.getMessage());
         }
      }
   }//editPersonalData

   public void myPlayerProfile() {
        //a player account's personal profile
       Boolean stillRunning = true;

        while(stillRunning) {
            userProfile(userID);
            System.out.println("\nWhat is your next action?");
            System.out.println("[1] Edit my information");
            if(getPlayerTeam().equals("N/A")) {
                System.out.println("[2] Join a team");
            } else {
                System.out.println("[2] See "+getPlayerTeam()+"'s Profile");
            }
            System.out.println("[3] See my team history");
            System.out.println("[4] Back");
            String userInput = GetInput.readLine();

            switch(userInput.toLowerCase()) {
                case "1":
                case "[1]":
                    editPersonalData();
                    break;
                case "2":
                case "[2]":
                    if(getPlayerTeam().equals("N/A")) {
                        teamSearch();
                    } else {
                        teamProfile(getPlayerTeam());
                    }
                    break;
                case "3":
                case "[3]":
                    viewMyTeams();
                    break;
                case "4":
                case "[4]":
                    stillRunning = false;
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
        }//while
   }//myplayerprofile

   public void myCoachProfile() {
        //a coach account's personal profile
        Boolean stillRunning = true;

        while(stillRunning) {
            userProfile(userID);
            System.out.println("\nWhat is your next action?");
            System.out.println("[1] Edit my information");
            System.out.println("[2] See my teams");
            System.out.println("[3] Back");
            String userInput = GetInput.readLine();

            switch(userInput.toLowerCase()) {
                case "1":
                case "[1]":
                    editPersonalData();
                    break;
                case "2":
                case "[2]":
                    viewMyTeams();
                    break;
                case "3":
                case "[3]":
                    stillRunning = false;
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
        }//while
   }//mycoachprofile

   public void myDirectorProfile() {
        //a director account's personal profile
        Boolean stillRunning = true;

        while(stillRunning) {
            userProfile(userID);
            System.out.println("\nWhat is your next action?");
            System.out.println("[1] Edit my information");
            System.out.println("[2] Back");
            String userInput = GetInput.readLine();

            switch(userInput.toLowerCase()) {
                case "1":
                case "[1]":
                    editPersonalData();
                    break;
                case "2":
                case "[2]":
                    stillRunning = false;
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
        }//while
   }//mydirectorprofile


   //
   //~~~~~~~~~~~~~~~~~~~~ player, coach, tournament, and team profile ~~~~~~~~~~~~~~~~~~~~
   //
   public void userProfile(Integer user_ID) {
       try {
            String query = "SELECT Username, FirstName, LastName, UserType FROM UserAccount WHERE User_ID=?;";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, user_ID);
            ResultSet profRs = stmt.executeQuery();

            if (profRs.next()) {
                String uname = profRs.getString(1);
                String fname = profRs.getString(2);
                String lname = profRs.getString(3);
                String uType = profRs.getString(4);

                System.out.println("\n\n--- " + uname + "'s account ---");
                System.out.println("First name: " + fname);
                System.out.println("Last name: " + lname);

                if (uType.equals("Player")) {
                    String tQuery = "SELECT TeamName FROM TeamMembership JOIN Players USING(Player_ID) WHERE User_ID=? AND DatePlayerLeft IS NULL LIMIT 1;";
                    PreparedStatement tStmt = conn.prepareStatement(tQuery);
                    tStmt.setInt(1, user_ID);
                    ResultSet tRs = tStmt.executeQuery();
                    if (tRs.next()) {
                        System.out.println("Team: " + tRs.getString(1));
                    }
                    tRs.close();
                    tStmt.close();
                } else if (uType.equals("Coach")) {
                    ArrayList<String> cTeams = new ArrayList<String>();
                    String tQuery = "SELECT TeamName FROM Teams JOIN Coaches USING(Coach_ID) WHERE User_ID=?;";
                    PreparedStatement tStmt = conn.prepareStatement(tQuery);
                    tStmt.setInt(1, user_ID);
                    ResultSet tRs = tStmt.executeQuery();
                    while (tRs.next()) {
                        cTeams.add(tRs.getString(1));
                    }
                    tRs.close();
                    tStmt.close();
                    System.out.println("Team(s): " + (cTeams.isEmpty() ? "N/A" : String.join(", ", cTeams)));
                }
                System.out.println("Account type: " + uType);
            }
            profRs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }//catch
   }//userProfile

   public void teamProfile(String teamName) {
        //displays all of a team's information
        Boolean stillRunning=true;
        String coach = "Unknown";
        Integer coachID = 0;
        String date = "Unknown";

        try {
            String query = "SELECT dateCreated, firstname, lastname, coaches.user_ID ";
            query += "FROM teams JOIN coaches USING(coach_id) JOIN useraccount USING(user_id) ";
            query += "WHERE teamName=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setString(1,teamName);
            rs = stmt.executeQuery();
            if(rs.next()) {
                date = rs.getString(1);
                coach = rs.getString(2)+" "+rs.getString(3);
                coachID = rs.getInt(4);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch

        while(stillRunning) {
            System.out.println("\n---"+teamName+"---");
            System.out.println("Created: "+date);
            System.out.println("Coached by: "+coach);
            System.out.println("Win rate: "+winRate(teamName)+"\n");

            System.out.println("[1] See game schedule");
            System.out.println("[2] See "+teamName+"'s tournaments");
            System.out.println("[3] See team roster");
            System.out.println("[4] "+coach+"'s profile");
            if(userType.equals("Player")) {
                if(getPlayerTeam().equals(teamName)) {
                    System.out.println("[5] Leave team");
                } else {
                    System.out.println("[5] Join team");
                }
                System.out.println("[6] Back");
            } else {
                System.out.println("[5] Back");
            }
            String userInput = GetInput.readLine();

            switch(userInput) {
                case "1":
                case "[1]":
                    gameScheduleTeam(teamName);
                    break;
                case "2":
                case "[2]":
                    teamTournaments(teamName);
                    break;
                case "3":
                case "[3]":
                    teamRoster(teamName);
                    break;
                case "4":
                case "[4]":
                    userProfile(coachID);
                    break;
                case "5":
                case "[5]":
                    //if it's a player, either join or leave a team. otherwise go back
                    if(userType.equals("Player")) {
                        if(getPlayerTeam().equals(teamName)) {
                            leaveTeam();
                        } else {
                            joinTeam(teamName);
                        }//else
                    } else {
                        stillRunning=false;
                    }//else
                    break;
                case "6":
                case "[6]":
                    stillRunning=false;
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
        }//while
   }//teamProfile

   public void tournamentProfileNotStarted(Integer tournamentID) {
            //displays a tournament that is open to registration's information
            Boolean stillRunning=true;
            String director = "Unknown";
            String dates = "Unknown";
            String game = "Unknown";
            String name = "Unknown";

            try {
                String query = "SELECT TournamentName, DATE_FORMAT(StartDate,\"%a, %b %D\"), DATE_FORMAT(EndDate,\"%a, %b %D\"), GameName, FirstName, LastName ";
                query += "FROM tournaments ";
                query += "JOIN games USING(game_id) JOIN directors USING(director_id) JOIN useraccount USING(user_id) ";
                query += "WHERE tournament_ID=?";
                PreparedStatement stmt = conn.prepareCall(query);
                stmt.setInt(1,tournamentID);
                rs = stmt.executeQuery();
                if(rs.next()) {
                    name = rs.getString(1);
                    director = rs.getString(5)+" "+rs.getString(6);
                    dates = rs.getString(2)+"-"+rs.getString(3);
                    game = rs.getString(4);
                }//if
            } catch(SQLException e) {
                e.printStackTrace();
            }//catch

            while(stillRunning) {
                System.out.println("\n---"+name+"---");
                System.out.println("Run by: "+director);
                System.out.println("Dates: "+dates);
                System.out.println("Game: "+game);
                myTeamStatusTournament(tournamentID);

                System.out.println("[1] Teams already registered for the tournament");
                System.out.println("[2] Register for tournament");
                System.out.println("[3] Back");

                String userInput = GetInput.readLine();

                switch(userInput) {
                    case "1":
                    case "[1]":
                        ArrayList<String> teams = GetTournamentTeams(tournamentID);
                        for(int i=0;i<teams.size();i++) {
                            System.out.println("- "+teams.get(i));
                        }//for
                        break;
                    case "2":
                    case "[2]":
                        selectTeamToRegisterForTournament(name, tournamentID);
                        break;
                    case "3":
                    case "[3]":
                        stillRunning=false;
                        break;
                    default:
                        System.out.println("User input not recognized. Please try again.");
                }//switch
            }//while
   }//tournamentProfileNotStarted


   //
   //~~~~~~~~~~~~~~~~~~~~ searches ~~~~~~~~~~~~~~~~~~~~
   //
   public void teamSearch() {
        //menu allowing a user to search teams. They can get a full list, or search by coach or name, then select a team

        System.out.println("\n--- Team Search ---");
        System.out.println("[1] All teams");
        System.out.println("[2] Search by team name");
        System.out.println("[3] Search by coach name");
        System.out.println("[4] Back");
        String userInput = GetInput.readLine();
        System.out.println("");

        String like = "";
        switch(userInput.toLowerCase()) {
            case "1":
            case "[1]":
                System.out.println("\n--- All teams ---");
                teamList("");
                break;
            case "2":
            case "[2]":
                System.out.print("Enter team name: ");
                userInput = GetInput.readLine();

                System.out.println("\n--- Search: "+userInput+" ---");
                like = "%" + userInput + "%";
                teamList("WHERE TeamName LIKE ? ",like);
                System.out.println("");
                break;
            case "3":
            case "[3]":
                System.out.print("Enter coach name(first, last, or username): ");
                userInput = GetInput.readLine();

                System.out.println("\n--- Search: "+userInput+" ---");
                like = "%" + userInput + "%";
                teamList("WHERE firstname LIKE ? OR lastname LIKE ? OR username LIKE ? ", like, like, like);
                System.out.println("");
                break;
            case "4":
            case "[4]":
                break;
            default:
                System.out.println("User input not recognized. Please try again.");
        }//switch
   }//teamsearch

   public void teamList(String modifier, String... likes) {
        try {
            ArrayList<String> teams = new ArrayList<String>();
            ArrayList<String> coaches = new ArrayList<String>();

            String query = "SELECT TeamName, firstname, lastname FROM teams ";
            query += "JOIN coaches USING(coach_id) JOIN useraccount USING(user_id) ";
            query += modifier;
            PreparedStatement stmt = conn.prepareStatement(query);
            for (int i = 0; i < likes.length; i++) {
                stmt.setString(i + 1, likes[i]);
            }
            rs = stmt.executeQuery();

            while(rs.next()) {
                String name = rs.getString(1);
                teams.add(name);
                String fname = rs.getString(2);
                String lname = rs.getString(3);
                coaches.add(fname+" "+lname);
            }//while

            if(teams.size()==0) {
                System.out.println("No teams found.");
            } else {
                for(int i=0; i<teams.size(); i++) {
                    System.out.println("["+(i+1)+"] "+teams.get(i)+" - Coach "+coaches.get(i));
                }//for
                System.out.println("["+(teams.size()+1)+"] Back");

                System.out.print("\nSelect a team or go back: ");
                Integer userInput = GetInput.readLineInt();
                if(userInput<=teams.size()) {
                    teamProfile(teams.get(userInput-1));
                } else if(userInput>teams.size()+1) {
                    System.out.println("User input not recognized. Please try again");
                }//else
            }//else
        } catch(SQLException e) {
                e.printStackTrace();
        }//catch
   }//teamlist

   public void tournamentSearch() {
        System.out.println("\n--- Tournament Search ---");
        System.out.println("[1] All tournaments");
        System.out.println("[2] Search by tournament name");
        System.out.println("[3] Search by director name");
        System.out.println("[4] Search by game");
        System.out.println("[5] Back");
        String userInput = GetInput.readLine();
        System.out.println("");

        String like = "";
        switch(userInput.toLowerCase()) {
            case "1":
            case "[1]":
                System.out.println("\n--- All tournaments ---");
                tournamentList("");
                break;
            case "2":
            case "[2]":
                System.out.print("Enter tournament name: ");
                userInput = GetInput.readLine();

                System.out.println("\n--- Search: "+userInput+" ---");
                like = "%"+userInput+"%";
                tournamentList("AND TournamentName LIKE ? ", like);
                System.out.println("");
                break;
            case "3":
            case "[3]":
                System.out.print("Enter director name(first, last, or username): ");
                userInput = GetInput.readLine();

                System.out.println("\n--- Search: "+userInput+" ---");
                like = "%"+userInput+"%";
                tournamentList("AND (firstname LIKE ? or lastname LIKE ? or username LIKE ?) ", like, like, like);
                System.out.println("");
                break;
            case "4":
            case "[4]":
                searchByGame();
                break;
            case "5":
            case "[5]":
                break;
            default:
                System.out.println("User input not recognized. Please try again.");
        }//switch
   }//tournament search

   public void tournamentList(String modifier, String... likes) {
        try {
            ArrayList<String> tournaments = new ArrayList<String>();
            ArrayList<String> directors = new ArrayList<String>();
            ArrayList<String> dates = new ArrayList<String>();
            ArrayList<String> tGames = new ArrayList<String>();
            ArrayList<Integer> ids = new ArrayList<Integer>();

            String query = "SELECT TournamentName, DATE_FORMAT(StartDate,\"%a, %b %D\"), DATE_FORMAT(EndDate,\"%a, %b %D\"), GameName, FirstName, LastName, tournament_ID FROM tournaments ";
            query += "JOIN games USING(game_id) JOIN directors USING(director_id) JOIN useraccount USING(user_id) ";
            query += "WHERE Status='Registration Open' ";
            query += modifier;
            PreparedStatement stmt = conn.prepareCall(query);
            for (int i = 0; i < likes.length; i++) {
                stmt.setString(i + 1, likes[i]);
            }
            rs = stmt.executeQuery();

            while(rs.next()) {
                String name = rs.getString(1);
                tournaments.add(name);
                String fname = rs.getString(5);
                String lname = rs.getString(6);
                directors.add(fname+" "+lname);
                String startDate = rs.getString(2);
                String endDate = rs.getString(3);
                dates.add(startDate+"-"+endDate);
                String game = rs.getString(4);
                tGames.add(game);
                Integer id = rs.getInt(7);
                ids.add(id);
            }//while

            if(tournaments.size()==0) {
                System.out.println("No tournaments found.");
            } else {
                for(int i=0; i<tournaments.size(); i++) {
                    System.out.println("["+(i+1)+"] "+tournaments.get(i)+" - Director "+directors.get(i)+" | "+tGames.get(i)+" | "+dates.get(i));
                }//for
                System.out.println("["+(tournaments.size()+1)+"] Back");

                System.out.print("\nSelect a tournament or go back: ");
                Integer userInput = GetInput.readLineInt();
                if(userInput<=tournaments.size()) {
                    tournamentProfileNotStarted(ids.get((userInput-1)));
                } else if(userInput>tournaments.size()+1) {
                    System.out.println("User input not recognized. Please try again");
                }//else
            }//else
        } catch(SQLException e) {
                e.printStackTrace();
        }//catch
   }//tournamentlist

   public void searchByGame() {
        try {
            ArrayList<String> games = new ArrayList<String>();

            String query = "SELECT GameName FROM games";
            PreparedStatement stmt = conn.prepareCall(query);
            rs = stmt.executeQuery();

            while(rs.next()) {
                String game = rs.getString(1);
                games.add(game);
            }//while

            for(int i=0; i<games.size(); i++) {
                System.out.println("["+(i+1)+"] "+games.get(i));
            }//for
            System.out.println("["+(games.size()+1)+"] Back");

            System.out.print("\nSelect a game or go back: ");
            Integer userInput = GetInput.readLineInt();
            if(userInput<=games.size()) {
                tournamentList("AND GameName=\""+games.get(userInput-1)+"\"");
            } else if(userInput>games.size()+1||userInput==0) {
                System.out.println("User input not recognized. Please try again");
            }//else
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//searchByGames


   //
   //~~~~~~~~~~~~~~~~~~~~ reports ~~~~~~~~~~~~~~~~~~~~
   //
   public void gameSchedule() {
        //Every game scheduled with the time, team, and opposing team
        System.out.println("\n--- Game Schedule ---");
        try {
            String query = "{CALL GetGameScheduleUser(?)}";
            CallableStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,userID);

            stmt.execute();
            rs = stmt.getResultSet();

            while(rs.next()) {
                String date = rs.getString(1);
                String hteam = rs.getString(2);
                String ateam = rs.getString(3);
                String game = rs.getString(4);
                System.out.println("- "+hteam+"-"+ateam+" | Playing "+game+" on "+date+"\n");
            }//while
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//gameSchedule

   public void gameScheduleTeam(String teamName) {
            //Every game scheduled with the time, team, and opposing team
            System.out.println("\n--- "+teamName+"'s Game Schedule ---");
            try {
                String query = "{CALL GetGameScheduleTeam(?)}";
                CallableStatement stmt = conn.prepareCall(query);
                stmt.setString(1,teamName);

                stmt.execute();
                rs = stmt.getResultSet();

                while(rs.next()) {
                    String date = rs.getString(1);
                    String hteam = rs.getString(2);
                    String ateam = rs.getString(3);
                    String game = rs.getString(4);
                    System.out.println(hteam+"-"+ateam);
                    System.out.println("Playing "+game+" on "+date+"\n");
                }//while
            } catch(SQLException e) {
                e.printStackTrace();
            }//catch
   }//gameScheduleTeam

   public void recentGamesTD() {
           try {
                String query = "SELECT Tournament_ID, TournamentName FROM Tournaments WHERE Director_ID=?;";
                PreparedStatement stmt = conn.prepareStatement(query);
                stmt.setInt(1, roleID);
                rs = stmt.executeQuery();

                while(rs.next()) {
                        //print tournament name
                        System.out.println("- "+rs.getString(2)+" -");

                        //checks that there is a match with results
                        boolean matchesWithWinner = false;

                        //get most recent completed match for this tournament
                        Integer tournament_id = rs.getInt(1);
                        query = "SELECT Match_ID ";
                        query += "FROM matches JOIN MatchResults USING(Match_ID) ";
                        query += "WHERE MatchResults.Tournament_ID=? ";
                        query += "AND matches.status='Completed' ";
                        query += "ORDER BY matches.Match_Date DESC LIMIT 1;";
                        PreparedStatement stmt3 = conn.prepareStatement(query);
                        stmt3.setInt(1, tournament_id);
                        ResultSet rs3 = stmt3.executeQuery();

                        if(rs3.next()) {
                            //get scores
                            Integer matchID = rs3.getInt(1);
                            query = "{CALL GetMatchWinner(?)}";
                            CallableStatement stmt2 = conn.prepareCall(query);
                            stmt2.setInt(1, matchID);

                            stmt2.execute();
                            ResultSet rs2 = stmt2.getResultSet();

                            if(rs2.next()) {
                                matchesWithWinner = true;
                                System.out.println(rs2.getString(1));
                                System.out.println(rs2.getString(2));
                                System.out.println(rs2.getString(3)+"\n");
                            }//if
                            rs2.close();
                            stmt2.close();
                        }//if
                        rs3.close();
                        stmt3.close();

                        if(!matchesWithWinner) {
                            System.out.println("Matches have not begun for this tournament\n");
                        }//if
                } //while
                stmt.close();
            } catch(SQLException e) {
                e.printStackTrace();
            }//catch
   }//recentGamesTD

   public void teamTournaments(String teamName) {
        //shows tournaments a team is currently participating in, user can select one to see it's information
        System.out.println("\n--- "+teamName+"'s Tournaments ---");
        ArrayList<String> tournaments = new ArrayList<String>();
        ArrayList<Integer> ids = new ArrayList<Integer>();
        try {
            String query = "SELECT TournamentName, Tournament_ID ";
            query += "FROM TournamentRegistration JOIN Tournaments USING(Tournament_ID) ";
            query += "WHERE TeamName=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setString(1,teamName);
            rs = stmt.executeQuery();

            while(rs.next()) {
                tournaments.add(rs.getString(1));
                ids.add(rs.getInt(2));
            } //while

            for(int i=0;i<tournaments.size();i++) {
                System.out.println("["+(i+1)+"] "+tournaments.get(i));
            }//for
            System.out.println("["+(tournaments.size()+1)+"] Back");

            System.out.print("Select a tournament to see it's page: ");
            Integer userInput = GetInput.readLineInt();

            if(userInput<=tournaments.size()) {
                System.out.println(tournaments.get(userInput-1));
            } else if(userInput>tournaments.size()+1||userInput==0) {
                System.out.println("User input not recognized. Please try again");
            }//else
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//teamTournaments

   public void viewMyTeams() {
      System.out.println("\n--- My Associated Teams ---");
      try {
         String query = "{CALL GetUserTeams(?)}";
         CallableStatement stmt = conn.prepareCall(query);
         stmt.setInt(1, userID);

         boolean hasResults = stmt.execute();
         if (hasResults) {
            ResultSet teamRs = stmt.getResultSet();
            boolean found = false;

            while (teamRs.next()) {
               found = true;
               if (userType.equals("Player")) {
                  String tName = teamRs.getString("TeamName");
                  String joined = teamRs.getString("DatePlayerJoined");
                  String left = teamRs.getString("DatePlayerLeft");
                  String status = (left == null) ? "Current Member" : "Left on " + left;
                  System.out.println("- " + tName + " | Joined: " + joined + " | Status: " + status);
               } else if (userType.equals("Coach")) {
                  String tName = teamRs.getString("TeamName");
                  String created = teamRs.getString("DateCreated");
                  System.out.println("- " + tName + " | Created: " + created);
               }
            }

            if (!found) {
               System.out.println("No teams associated with your account yet.");
            }
            teamRs.close();
         }
         stmt.close();
      } catch (SQLException e) {
         e.printStackTrace();
      }
   }//viewMyTeams

   public ArrayList<String> GetTournamentTeams(Integer tournamentID) {
        //gets every team associated with a tournament
        ArrayList<String> teams = new ArrayList<String>();
        try {
            String query = "SELECT TeamName FROM TournamentRegistration ";
            query += "WHERE Tournament_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,tournamentID);
            rs = stmt.executeQuery();

            while(rs.next()) {
                teams.add(rs.getString(1));
            } //while
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
        return teams;
   }//GetTournamentTeams

   public void myTeamStatusTournament(Integer tournamentID) {
        //the status of teams that are in a given tournament
        System.out.println("");
        ArrayList<String> teams = getCoachTeam();
        for(int i=0;i<teams.size();i++) {
            String status = checkRegistrationStatus(tournamentID, teams.get(i));
            if(status.equals("Pending") || status.equals("Accepted")) {
                System.out.println(teams.get(i)+": "+status);
            }//if
        }//for
        System.out.println("");
   }//myTeamStatusTournament

   public void teamRoster(String teamName) {
        //see team roster
        System.out.println("--- "+teamName+"'s Roster ---");
        try {
            ArrayList<String> players = new ArrayList<String>();
            ArrayList<Integer> ids = new ArrayList<Integer>();

            String query = "SELECT DISTINCT username, user_id FROM teammembership ";
            query += "JOIN players USING(player_id) JOIN useraccount USING(user_id) ";
            query += "WHERE teamName=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setString(1,teamName);
            rs = stmt.executeQuery();

            while(rs.next()) {
                String username = rs.getString(1);
                players.add(username);
                Integer id = rs.getInt(2);
                ids.add(id);
            }//while

            if(players.size()==0) {
                System.out.println("No players found.");
            } else {
                for(int i=0; i<players.size(); i++) {
                    System.out.println("["+(i+1)+"] "+players.get(i));
                }//for
                System.out.println("["+(players.size()+1)+"] Back");

                System.out.print("\nSelect a team member to go to their profile: ");
                Integer userInput = GetInput.readLineInt();
                if(userInput<=players.size()) {
                    userProfile(ids.get((userInput-1)));
                    System.out.println("");
                } else if(userInput>players.size()+1) {
                    System.out.println("User input not recognized. Please try again");
                }//else
            }//else
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//teamRoster

   public String winRate(String teamName) {
        //gets a teams win percentage
        String percentage = "Unknown";
        try {
            String query = "{CALL GetTeamWinRate(?)}";
            CallableStatement stmt = conn.prepareCall(query);
            stmt.setString(1,teamName);

            stmt.execute();
            rs = stmt.getResultSet();

            if(rs.next()) {
                percentage = Objects.toString(rs.getBigDecimal(1),"Unknown")+"%";
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
        return percentage;
   }//winRate

   //
   //~~~~~~~~~~~~~~~~~~~~ actions ~~~~~~~~~~~~~~~~~~~~
   //
   public void createTeam() {
        try{
            // Coach is creating a team 
            System.out.println("--- Create a new team ---");
            System.out.print("Enter team name: ");
            String teamName = GetInput.readLine().trim();

            if (teamName.isEmpty()) {
                System.out.println("Error, must enter a valid team name");
                return;
            }

            String query = "INSERT INTO Teams (TeamName, Coach_ID, DateCreated) ";
            query += "VALUES (?, ?, CURRENT_DATE())";

            PreparedStatement insertStmt = conn.prepareStatement(query);

            insertStmt.setString(1, teamName);
            insertStmt.setInt(2, roleID);

            int rows = insertStmt.executeUpdate();

            if (rows > 0) {
                System.out.println("\nSuccess! " + teamName + " has been created.");
            }

            insertStmt.close();

        } catch (SQLException e) {
            System.out.println("\nError creating team.");
            System.out.println("Error Type: " + e.getMessage());
        }
   }//createteam

   public void createTournament() {
        try {
            //tournament directors create a tournament
            System.out.println("\n--- Create a Tournament ---");
            System.out.print("Enter tournament name: ");
            String tournamentName = GetInput.readLine().trim();

            if (tournamentName.isEmpty()) {
                System.out.println("Error, must enter tournament name");
                return;
            }
            // Display available games for tournament creation
            System.out.println("Available games for tournament");
            ArrayList<Integer> gameIDs = new ArrayList<Integer>();
            ArrayList<String> games = new ArrayList<String>();
            String query = "SELECT Game_ID, GameName FROM Games";
            PreparedStatement stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();
            while(rs.next()) {
                int gameID = rs.getInt(1);
                String game = rs.getString(2);
                gameIDs.add(gameID);
                games.add(game);
            }
            // Display available games
            for (int i = 0; i < games.size(); i++) {
                System.out.println("[" + (i + 1) + "] " + games.get(i));
            }
            System.out.print("Select game: ");
            int choice = GetInput.readLineInt();
            if (choice < 1 || choice > games.size()) {
                System.out.println("Error, invalid game selected.");
                return;
            }
            int selectedGameID = gameIDs.get(choice - 1);
            // Request tournament start and end dates
            System.out.print("Enter start date [YYYY-MM-DD]: ");
            String start = GetInput.readLine();
            System.out.print("Enter end date [YYYY-MM-DD]: ");
            String end = GetInput.readLine();
            java.sql.Date startDate = java.sql.Date.valueOf(start);
            java.sql.Date endDate = java.sql.Date.valueOf(end);
            // Insert tournament
            query = "INSERT INTO Tournaments" ;
            query += "(Director_ID, Game_ID, TournamentName, StartDate, EndDate, Status)" ;
            query += "VALUES (?,?,?,?,?,?)";
            PreparedStatement insertStmt = conn.prepareStatement(query);
            insertStmt.setInt(1,roleID);
            insertStmt.setInt(2,selectedGameID);
            insertStmt.setString(3,tournamentName);
            insertStmt.setDate(4,startDate);
            insertStmt.setDate(5,endDate);
            insertStmt.setString(6,"Registration Open");
            insertStmt.executeUpdate();
            System.out.println("OK! "+tournamentName+" has been created");
        } catch(SQLException e) {
            System.out.println("\nError, tournament could not be created");
            e.printStackTrace();
        }
   }//createtournament

   public void addMatch(Integer TournamentID, String homeTeam, String awayTeam, Integer game, String date) {
        //adds a match to a given tournament
        try {
            String query = "INSERT INTO Matches (HomeTeamName, AwayTeamName, Game_ID, Tournament_ID, Match_Date, Status) ";
            query += "VALUES (?,?,?,?,?,'Scheduled') ";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(4,TournamentID);
            stmt.setString(1,homeTeam);
            stmt.setString(2,awayTeam);
            stmt.setInt(3,game);
            stmt.setObject(5, LocalDate.parse(date, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            stmt.execute();
            System.out.println("OK! "+homeTeam+" vs "+awayTeam+" match was created.\n");
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//add match

   public void joinTeam(String newTeam) {
        //player switches their team
        System.out.println("Are you sure you would like to change teams from "+getPlayerTeam()+" to "+newTeam+"?");
        System.out.println("[Yes]");
        System.out.println("[No]");
        String userInput = GetInput.readLine();

        switch(userInput.toLowerCase()) {
            case "yes":
            case "y":
                //join the team
                try {
                    String query = "{CALL PlayerJoinsTeam(?,?)}";
                    CallableStatement stmt = conn.prepareCall(query);
                    stmt.setInt(1,userID);
                    stmt.setString(2,newTeam);

                    stmt.execute();
                    System.out.println("OK! You will join on "+newTeam+"\n");
                } catch(SQLException e) {
                    e.printStackTrace();
                }//catch
                break;
            case "no":
            case "n":
                //leave
                System.out.println("OK! You will remain on "+getPlayerTeam()+"\n");
                break;
            default:
                System.out.println("User input not recognized. Please try again.");
        }//switch
   }//joinTeam

   public void leaveTeam() {
        System.out.println("Are you sure you would like to leave "+getPlayerTeam()+"?");
        System.out.println("[Yes]");
        System.out.println("[No]");
        String userInput = GetInput.readLine();

        switch(userInput.toLowerCase()) {
            case "yes":
            case "y":
                //leave the team
                try {
                    String query = "{CALL PlayerLeavesTeam(?)}";
                    CallableStatement stmt = conn.prepareCall(query);
                    stmt.setInt(1,userID);

                    stmt.execute();
                } catch(SQLException e) {
                    e.printStackTrace();
                }//catch
                break;
            case "no":
            case "n":
                //leave
                System.out.println("OK! You will remain on "+getPlayerTeam()+"\n");
                break;
            default:
                System.out.println("User input not recognized. Please try again.");
        }//switch
   }//leaveTeam

   public void selectTeamToRegisterForTournament(String tournamentName, Integer id) {
        //allows a coach to register for a tournament with one of their teams
        ArrayList<String> teams = getCoachTeam();
        ArrayList<String> filteredTeams = new ArrayList<String>();

        System.out.println("--- Register for "+tournamentName+" ---");

        for(int i=0;i<teams.size();i++) {
            if(!isTeamOnTournament(id, teams.get(i))) {
                filteredTeams.add(teams.get(i));
            }//if
        }//for

        if(filteredTeams.size()==0) {
            System.out.println("You do not have any teams available to register for this tournament");
        } else {
            for(int i=0;i<filteredTeams.size();i++) {
                System.out.println("["+(i+1)+"] "+filteredTeams.get(i));
            }//for

            Integer userInput = GetInput.readLineInt();

            if(userInput<=teams.size()) {
                registerForTournament(filteredTeams.get(userInput-1),id,tournamentName);
            } else if(userInput>teams.size()+1||userInput==0) {
                System.out.println("User input not recognized. Please try again");
            }//else
        }//else
   }//selectTeamToRegisterForTournament

   public void registerForTournament(String TeamName, Integer tournamentID, String tournamentName) {
            //team registers for tournament
            System.out.println("Are you sure you would like to register "+TeamName+" for "+tournamentName+"?");
            System.out.println("[Yes]");
            System.out.println("[No]");
            String userInput = GetInput.readLine();

            switch(userInput.toLowerCase()) {
                case "yes":
                case "y":
                    //register
                    try {
                        String query = "INSERT INTO TournamentRegistration (Tournament_ID, TeamName, DateRegistered, Status) ";
                        query += "VALUES (?,?,CURRENT_DATE(),?) ";
                        PreparedStatement stmt = conn.prepareCall(query);
                        stmt.setInt(1,tournamentID);
                        stmt.setString(2,TeamName);
                        stmt.setString(3,"Pending");

                        stmt.execute();
                        System.out.println("OK! "+TeamName+" is registered for "+tournamentName+".\n");
                    } catch(SQLException e) {
                        e.printStackTrace();
                    }//catch
                    break;
                case "no":
                case "n":
                    //leave
                    System.out.println("OK! "+TeamName+" is not registered for "+tournamentName+".\n");
                    break;
                default:
                    System.out.println("User input not recognized. Please try again.");
            }//switch
   }//registerForTournament

   public void addMatchToTournament() {
        // Create a game for a tournament
        ArrayList<Integer> tournamentIDs = new ArrayList<Integer>();
        ArrayList<String> tournamentNames = new ArrayList<String>();
        System.out.println("\n--- My Tournaments ---");

        try {
            String query = "SELECT Tournament_ID, TournamentName ";
            query += "FROM tournaments ";
            query += "WHERE Director_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,roleID);
            rs = stmt.executeQuery();

            while(rs.next()) {
                tournamentNames.add(rs.getString(2));
                tournamentIDs.add(rs.getInt(1));
            }

            for(int i=0; i<tournamentNames.size(); i++) {
                System.out.println("["+(i+1)+"] "+tournamentNames.get(i));
            }//for
            System.out.println("["+(tournamentNames.size()+1)+"] Back");

            System.out.print("\nSelect a tournament to add a game: ");
            Integer userInput = GetInput.readLineInt();

            if(userInput<=tournamentNames.size()) {
                selectTeamToAddMatch(tournamentIDs.get(userInput-1), tournamentNames.get(userInput-1));
            } else if(userInput>tournamentNames.size()+1) {
                System.out.println("User input not recognized. Please try again");
            }//else
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//addMatchToTournament

   public void selectTeamToAddMatch(Integer TournamentID, String tournamentName) {
        //select a team in a given tournament to add a match to
        System.out.println("\n--- Teams Registered For "+tournamentName+" ---");
        
        ArrayList<String> teams = new ArrayList<String>();
        ArrayList<String> games = new ArrayList<String>();
        ArrayList<Integer> gameIDs = new ArrayList<Integer>();
        try {
            //get teams
            String query = "SELECT TeamName ";
            query += "FROM tournamentregistration ";
            query += "WHERE Tournament_ID=? AND Status='Accepted';";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,TournamentID);

            rs = stmt.executeQuery();
            while(rs.next()) {
                teams.add(rs.getString(1));
            }//while

            //get games
            query = "SELECT GameName, Game_ID ";
            query += "FROM games;";
            PreparedStatement stmt2 = conn.prepareCall(query);

            ResultSet rs2 = stmt2.executeQuery();
            while(rs2.next()) {
                games.add(rs2.getString(1));
                gameIDs.add(rs2.getInt(2));
            }//while

            String hTeam = "";
            String aTeam = "";
            Integer game = 1;
            String date = "";
            if(teams.size()>1) {
                System.out.println("- "+tournamentName+"'s Accepted Teams -");

                for(int i=0; i<teams.size(); i++) {
                    System.out.println("["+(i+1)+"] "+teams.get(i));
                }//for

                Boolean loopRunning=true;
                Integer userInput = 0;
                while(loopRunning) {
                    System.out.print("\nSelect home team: ");
                    userInput = GetInput.readLineInt();

                    if(userInput<=teams.size()) {
                        hTeam=teams.get(userInput-1);
                        loopRunning=false;
                    } else if(userInput>teams.size()+1) {
                        System.out.println("User input not recognized. Please try again");
                    } //else
                }//while

                loopRunning=true;
                while(loopRunning) {
                    System.out.print("Select away team: ");
                    userInput = GetInput.readLineInt();
                    if (userInput < 1 || userInput > teams.size()) {
                        System.out.println("User input not recognized. Please try again");
                    } else if (teams.get(userInput-1).equals(hTeam)) {
                        System.out.println("Please select a different team for your away team");
                    } else {
                        aTeam = teams.get(userInput-1);
                        loopRunning = false;
                    }//else
                }//while

                for(int i=0; i<games.size(); i++) {
                    System.out.println("["+(i+1)+"] "+games.get(i));
                }//for

                loopRunning=true;
                while(loopRunning) {
                    System.out.print("Select game: ");
                    userInput = GetInput.readLineInt();
                    if(userInput<=games.size()) {
                        game=gameIDs.get(userInput-1);
                        loopRunning=false;
                    } else if(userInput>games.size()+1) {
                        System.out.println("User input not recognized. Please try again");
                    } //else
                }//while

                loopRunning=true;
                Pattern DATE_PATTERN = Pattern.compile("^(0[1-9]|[12]\\d|3[01])/(0[1-9]|1[0-2])/\\d{4}$");

                while(loopRunning) {
                    System.out.print("Please enter date(DD/MM/YYYY): ");
                    String userInputDate = GetInput.readLine();
                    if(!DATE_PATTERN.matcher(userInputDate).matches()) {
                        System.out.println("Please make sure your date is in the format DD/MM/YYYY");
                    } else {
                        date=userInputDate;
                        loopRunning=false;
                    }//else
                }//while

                addMatch(TournamentID, hTeam, aTeam, game, date);
            } else {
                System.out.println("Not enough teams registered for "+tournamentName);
            }//else
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//selectTeamToaddMatch

   public void approveTeam(Integer tournamentID, String teamName) {
        //tournament director approves a team to register for a tournament
        try {
            String query = "UPDATE tournamentregistration ";
            query += "SET Status='Accepted' ";
            query += "WHERE tournament_ID=? AND TeamName=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,tournamentID);
            stmt.setString(2,teamName);
            stmt.execute();

            System.out.println("\n"+teamName+" approved!");
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//approveTeam

   //
   //~~~~~~~~~~~~~~~~~~~~ get user info ~~~~~~~~~~~~~~~~~~~~
   //
   public void getPlayerID() {
        try {
            String query = "SELECT Player_ID FROM Players ";
            query += "WHERE User_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,userID);
            rs = stmt.executeQuery();
            if(rs.next()) {
                roleID = rs.getInt(1);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//getPlayerID

   public void getCoachID() {
        try {
            String query = "SELECT Coach_ID FROM Coaches ";
            query += "WHERE User_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,userID);
            rs = stmt.executeQuery();
            if(rs.next()) {
                roleID = rs.getInt(1);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//getCoachID

   public void getDirectorID() {
        try {
            String query = "SELECT Director_ID FROM Directors ";
            query += "WHERE User_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,userID);
            rs = stmt.executeQuery();
            if(rs.next()) {
                roleID = rs.getInt(1);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//getDirectorID

   public String getPlayerTeam() {
        try {
            String query = "SELECT TeamName FROM TeamMembership ";
            query += "WHERE Player_ID=? AND DatePlayerLeft IS NULL LIMIT 1;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,roleID);
            rs = stmt.executeQuery();
            if(rs.next()) {
                return rs.getString(1);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
        return "N/A";
   }//getPlayerTeam

   public ArrayList<String> getCoachTeam() {
        ArrayList<String> teams = new ArrayList<String>();
        try {
            String query = "SELECT TeamName FROM Teams ";
            query += "WHERE Coach_ID=?;";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,roleID);
            rs = stmt.executeQuery();
            while(rs.next()) {
                teams.add(rs.getString(1));
            }//while
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
        return teams;
   }//getCoachTeam

   public Boolean isTeamOnTournament(Integer tournamentID, String TeamName) {
        ArrayList<String> teams = GetTournamentTeams(tournamentID);
        Boolean onTournament = false;

        for(int i=0;i<teams.size();i++) {
            if(TeamName.equals(teams.get(i))) {
                onTournament = true;
            }//if
        }//for
        return onTournament;
   }//isTeamOnTournament

   public String checkRegistrationStatus(Integer tournamentID, String TeamName) {
        String results = "N/A";
        try {
            String query = "{CALL checkRegistrationStatus(?,?)}";
            CallableStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,tournamentID);
            stmt.setString(2,TeamName);
            stmt.execute();
            rs = stmt.getResultSet();

            if(rs.next()) {
                results = rs.getString(1);
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
        return results;
   }//checkRegistrationStatus

   public void pendingTeams() {
        // select a tournament to see teams that are pending approval
        ArrayList<Integer> tournamentIDs = new ArrayList<Integer>();
        ArrayList<String> tournamentNames = new ArrayList<String>();
        System.out.println("\n--- Tournaments With Teams Awaiting Registration ---");

        try {
            String query = "SELECT DISTINCT Tournament_ID, TournamentName ";
            query += "FROM tournaments JOIN tournamentRegistration USING(Tournament_ID) ";
            query += "WHERE Director_ID=? AND tournamentRegistration.Status='Pending';";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,roleID);
            rs = stmt.executeQuery();

            while(rs.next()) {
                tournamentNames.add(rs.getString(2));
                tournamentIDs.add(rs.getInt(1));
            }

            for(int i=0; i<tournamentNames.size(); i++) {
                System.out.println("["+(i+1)+"] "+tournamentNames.get(i));
            }//for
            System.out.println("["+(tournamentNames.size()+1)+"] Back");

            System.out.print("\nSelect a tournament to check it's pending teams: ");
            Integer userInput = GetInput.readLineInt();

            if(userInput<=tournamentNames.size()) {
                pendingTeamsByTournament(tournamentIDs.get(userInput-1), tournamentNames.get(userInput-1));
            } else if(userInput>tournamentNames.size()+1) {
                System.out.println("User input not recognized. Please try again");
            }//else

        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//pendingTeams

   public void pendingTeamsByTournament(Integer TournamentID, String tournamentName) {
        //see teams that are pending approval
        ArrayList<String> teams = new ArrayList<String>();
        ArrayList<String> status = new ArrayList<String>();
        try {
            String query = "SELECT TeamName, Status ";
            query += "FROM tournamentregistration ";
            query += "WHERE Tournament_ID=? AND Status='Pending';";
            PreparedStatement stmt = conn.prepareCall(query);
            stmt.setInt(1,TournamentID);

            rs = stmt.executeQuery();
            while(rs.next()) {
                teams.add(rs.getString(1));
                status.add(rs.getString(2));
            }//while

            if(teams.size()>0) {
                System.out.println("- "+tournamentName+"'s Pending Teams -");

                for(int i=0; i<teams.size(); i++) {
                    System.out.println("["+(i+1)+"] "+teams.get(i));
                }//for
                System.out.println("["+(teams.size()+1)+"] Back");

                System.out.print("\nSelect a team to approve: ");
                Integer userInput = GetInput.readLineInt();
                if(userInput<=teams.size()) {
                    if(status.get(userInput-1).equals("Pending")) {
                        approveTeam(TournamentID, (teams.get(userInput-1)));
                    } else if(userInput>teams.size()+1) {
                        System.out.println("User input not recognized. Please try again");
                    }//else
                } else {
                    System.out.println("No pending teams for "+tournamentName);
                }//else
            }//if
        } catch(SQLException e) {
            e.printStackTrace();
        }//catch
   }//pendingTeamsByTournament

}
