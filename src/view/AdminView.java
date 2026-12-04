package view;

import entity.User;

final class AdminView extends MenuView{
    AdminView(ConsoleInput input, User user, ResourceConsole resources, ReserveConsole reserves) {
        super(input, user, resources,reserves);
    }

    @Override
    void showMenu() {
        ConsoleOutput.showResourceMenu(true);
    }
}
