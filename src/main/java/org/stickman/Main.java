package org.stickman;

import org.stickman.cli.Menu;

/**
 * Entry point of the application.
 */
public class Main {

    /**
     * Initializes the CLI menu and starts the application.
     */
    static void main() {
        Menu menu = new Menu();
        menu.run();
    }
}