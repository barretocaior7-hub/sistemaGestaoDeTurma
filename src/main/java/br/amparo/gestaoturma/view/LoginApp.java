package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.UsuarioDAO;
import br.amparo.gestaoturma.model.Usuario;
import br.amparo.gestaoturma.util.SessaoUsuario;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

/**
 * Tela de Login do sistema - VERSÃO DESKTOP
 * 
 * @author Professor de Informática
 * @version 3.0
 */
public class LoginApp extends Application {

    private TextField txtEmail;
    private PasswordField txtSenha;
    private UsuarioDAO usuarioDAO;
    private Stage primaryStage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.usuarioDAO = new UsuarioDAO();

        primaryStage.setTitle("Sistema de Gestão de Turma - Login");
        primaryStage.setWidth(1000);
        primaryStage.setHeight(650);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);

        Scene scene = new Scene(criarTelaLogin());
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // =========================
    // TELA DE LOGIN (DESKTOP)
    // =========================
    private BorderPane criarTelaLogin() {

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: white;");

        // Container central (conteúdo do login)
        VBox container = new VBox(15);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(40));
        container.setMaxWidth(420);

        Label lblLogo = new Label("🎓");
        lblLogo.setFont(Font.font(60));

        Label lblTitulo = new Label("Gestão de Turma");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        lblTitulo.setTextFill(Color.web("#2c3e50"));

        Label lblSubtitulo = new Label("Sistema Acadêmico");
        lblSubtitulo.setFont(Font.font("Arial", 14));
        lblSubtitulo.setTextFill(Color.web("#7f8c8d"));

        Separator separador = new Separator();
        separador.setMaxWidth(300);

        Label lblEmail = new Label("📧 Email:");
        lblEmail.setFont(Font.font("Arial", FontWeight.BOLD, 12));

        txtEmail = new TextField();
        txtEmail.setPromptText("seu.email@escola.com");
        txtEmail.setPrefHeight(35);
        txtEmail.setMaxWidth(320);

        Label lblSenha = new Label("🔒 Senha:");
        lblSenha.setFont(Font.font("Arial", FontWeight.BOLD, 12));

        txtSenha = new PasswordField();
        txtSenha.setPromptText("Digite sua senha");
        txtSenha.setPrefHeight(35);
        txtSenha.setMaxWidth(320);

        Button btnEntrar = new Button("🚀 Entrar");
        btnEntrar.setPrefWidth(320);
        btnEntrar.setPrefHeight(40);
        btnEntrar.setStyle(
                "-fx-background-color: #27ae60;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14;" +
                "-fx-font-weight: bold;"
        );
        btnEntrar.setOnAction(e -> fazerLogin());

        txtSenha.setOnAction(e -> fazerLogin());

        Button btnCadastro = new Button("📝 Criar Nova Conta");
        btnCadastro.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #3498db;" +
                "-fx-underline: true;"
        );
        btnCadastro.setOnAction(e -> abrirTelaCadastro());


        container.getChildren().addAll(
                lblLogo,
                lblTitulo,
                lblSubtitulo,
                separador,
                lblEmail, txtEmail,
                lblSenha, txtSenha,
                btnEntrar,
                btnCadastro
        );

        root.setCenter(container);
        return root;
    }

    // =========================
    // LOGIN
    // =========================
    private void fazerLogin() {
        String email = txtEmail.getText().trim();
        String senha = txtSenha.getText();

        if (email.isEmpty() || senha.isEmpty()) {
            mostrarAlerta("Campos Obrigatórios", "Por favor, preencha email e senha.", Alert.AlertType.WARNING);
            return;
        }

        Usuario usuario = usuarioDAO.autenticar(email, senha);

        if (usuario != null) {
            SessaoUsuario.getInstancia().setUsuarioLogado(usuario);
            abrirTelaPrincipal(usuario);
        } else {
            mostrarAlerta("Login Inválido", "Email ou senha incorretos.", Alert.AlertType.ERROR);
            txtSenha.clear();
            txtEmail.requestFocus();
        }
    }

    private void abrirTelaPrincipal(Usuario usuario) {
        try {
            AppPrincipalResponsivo app = new AppPrincipalResponsivo();
            Stage novoStage = new Stage();
            app.start(novoStage);
            primaryStage.close();
        } catch (Exception e) {
            mostrarAlerta("Erro", "Erro ao abrir sistema: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void abrirTelaCadastro() {
        try {
            TelaCadastroUsuario telaCadastro = new TelaCadastroUsuario();
            Stage cadastroStage = new Stage();
            telaCadastro.start(cadastroStage);
        } catch (Exception e) {
            mostrarAlerta("Erro", "Erro ao abrir cadastro: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void mostrarAlerta(String titulo, String mensagem, Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }
}
