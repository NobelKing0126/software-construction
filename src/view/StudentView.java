package view;

import entity.User;

public class StudentView extends MenuView {
    StudentView(ConsoleInput input, User user, ResourceConsole resources, ReserveConsole reserves) {
        super(input, user, resources, reserves);
    }
    @Override
    public void showMenu() {
        ConsoleOutput.showResourceMenu(false);
    }
}
