package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class mainFX extends Application {

    public static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        showLogin();
    }

    public static void showLogin() throws Exception {
        chargerScene("/view/Login.fxml", "Connexion", 480, 560);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    public static void showDashboard() throws Exception {
        chargerScene("/view/Dashboard.fxml", "Tableau de bord", 1280, 760);
        primaryStage.setResizable(true);
        primaryStage.centerOnScreen();
    }

    public static void chargerScene(String fxml, String titre, double w, double h) throws Exception {
        FXMLLoader loader = new FXMLLoader(mainFX.class.getResource(fxml));
        Parent root = loader.load();
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(mainFX.class.getResource("/view/style.css").toExternalForm());
        primaryStage.setTitle("ISIG Paris – " + titre);
        primaryStage.setScene(scene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
