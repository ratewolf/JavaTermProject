package final_project;

import final_project.controller.MainController;

public class Main {
    public static void main(String[] args) {
        MainController controller = new MainController();

        // 실행 인수로 결과 공유 링크(pyc://result/...)를 주면 그 결과를 바로 보여 준다.
        if (args.length == 1) {
            controller.openSharedLink(args[0]);
        }
    }
}
