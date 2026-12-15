package org.stickman.cli;

public class Menu {

    public void run() {
        boolean running = true;

        while (running) {
            showMenu();
            String choice = IO.readln();

            switch (choice) {
                case "1" -> IO.println("Import file");
                case "2" -> IO.println("Import directory");
                case "3" -> IO.println("Full-text search");
                case "4" -> IO.println("Vector search");
                case "5" -> IO.println("Search history");
                case "6" -> IO.println("Statistics");
                case "0" -> running = false;
                default -> IO.println("Invalid option.");
            }
        }
    }

    public void showMenu() {
        System.out.println("\n=== STICKMAN ===");
        System.out.println("1. Import file");
        System.out.println("2. Import directory");
        System.out.println("3. Full-text search");
        System.out.println("4. Vector search");
        System.out.println("5. Search history");
        System.out.println("6. Statistics");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");
    }
}