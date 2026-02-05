package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.UsuarioDAO;
import br.amparo.gestaoturma.dao.TurmaDAO;
import br.amparo.gestaoturma.dao.AlunoDAO;
import br.amparo.gestaoturma.model.TipoUsuario;
import br.amparo.gestaoturma.model.Turma;
import br.amparo.gestaoturma.model.Usuario;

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
 * Tela de Cadastro - PADRÃO DESKTOP (IGUAL LOGIN)
 */
public class TelaCadastroUsuario extends Application {

    private TextField txtNome;
    private TextField txtCPF;
    private TextField txtEmail;
    private PasswordField txtSenha;
    private PasswordField txtConfirmarSenha;
    private ComboBox<TipoUsuario> cbTipoUsuario;
    private ComboBox<Turma> cbTurma;

    private UsuarioDAO usuarioDAO;
    private TurmaDAO turmaDAO;
    private AlunoDAO alunoDAO;

    @Override
    public void start(Stage stage) {
        this.usuarioDAO = new UsuarioDAO();
        this.turmaDAO = new TurmaDAO();
        this.alunoDAO = new AlunoDAO();

        stage.setTitle("Cadastro de Usuário");
        stage.setWidth(700);
        stage.setHeight(650);
        stage.setMinWidth(600);
        stage.setMinHeight(600);

        Scene scene = new Scene(criarTelaCadastro());
        stage.setScene(scene);
        stage.show();
    }

    private BorderPane criarTelaCadastro() {

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(40));
        root.setStyle("-fx-background-color: white;");

        VBox formulario = new VBox(15);
        formulario.setAlignment(Pos.CENTER);
        formulario.setMaxWidth(500);

        Label lblTitulo = new Label("Criar Nova Conta");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 26));
        lblTitulo.setTextFill(Color.web("#2c3e50"));

        Separator separador = new Separator();
        separador.setMaxWidth(400);

        txtNome = criarCampoTexto("Nome Completo");
        txtCPF = criarCampoTexto("000.000.000-00");
        txtEmail = criarCampoTexto("seu.email@escola.com");
        txtSenha = criarCampoSenha("Mínimo 4 caracteres");
        txtConfirmarSenha = criarCampoSenha("Digite a senha novamente");

        cbTipoUsuario = new ComboBox<>();
        cbTipoUsuario.getItems().addAll(TipoUsuario.values());
        cbTipoUsuario.setPromptText("Selecione o tipo de usuário");
        cbTipoUsuario.setPrefHeight(35);
        cbTipoUsuario.setMaxWidth(Double.MAX_VALUE);

        cbTurma = new ComboBox<>();
        cbTurma.getItems().addAll(turmaDAO.listarTodos());
        cbTurma.setPromptText("Selecione a turma (apenas para Alunos)");
        cbTurma.setPrefHeight(35);
        cbTurma.setMaxWidth(Double.MAX_VALUE);
        cbTurma.setVisible(false);

        // Rótulos que serão atualizados dinamicamente
        Label lblNome = criarLabel("Nome");
        Label lblCPF = criarLabel("CPF");
        Label lblEmail = criarLabel("Email");
        Label lblSenha = criarLabel("Senha");
        Label lblConfirmar = criarLabel("Confirmar Senha");
        Label lblTipo = criarLabel("Tipo de Usuário");
        Label lblTurma = criarLabel("Turma");

        // Mostrar campo de turma apenas quando TipoUsuario for ALUNO
        cbTipoUsuario.valueProperty().addListener((obs, oldV, newV) -> {
            if (newV == null) {
                cbTurma.setVisible(false);
                txtSenha.setDisable(false);
                txtConfirmarSenha.setDisable(false);
            } else if (newV == TipoUsuario.ALUNO) {
                cbTurma.setVisible(true);
                // Aluno: CPF/Email opcionais
                txtSenha.clear();
                txtConfirmarSenha.clear();
                txtSenha.setDisable(false);
                txtConfirmarSenha.setDisable(false);
                lblCPF.setText("CPF (opcional)");
                lblEmail.setText("Email (opcional)");
                txtCPF.setPromptText("000.000.000-00 (opcional)");
                txtEmail.setPromptText("seu.aluno@escola.com (opcional)");
            } else if (newV == TipoUsuario.PROFESSOR) {
                cbTurma.setVisible(false);
                // Professor: senha automática e CPF/Email obrigatórios
                txtSenha.setText("123456");
                txtConfirmarSenha.setText("123456");
                txtSenha.setDisable(true);
                txtConfirmarSenha.setDisable(true);
                lblCPF.setText("CPF do Professor");
                lblEmail.setText("Email do Professor");
                txtCPF.setPromptText("000.000.000-00");
                txtEmail.setPromptText("professor@escola.com");
            } else {
                cbTurma.setVisible(false);
                txtSenha.setDisable(false);
                txtConfirmarSenha.setDisable(false);
            }
        });

        HBox botoes = new HBox(15);
        botoes.setAlignment(Pos.CENTER);

        Button btnCadastrar = new Button("Cadastrar");
        btnCadastrar.setPrefWidth(160);
        btnCadastrar.setPrefHeight(40);
        btnCadastrar.setStyle(
            "-fx-background-color: #27ae60;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: bold;"
        );
        btnCadastrar.setOnAction(e -> cadastrarUsuario());

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setPrefWidth(160);
        btnCancelar.setPrefHeight(40);
        btnCancelar.setStyle(
            "-fx-background-color: #e74c3c;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: bold;"
        );
        btnCancelar.setOnAction(e -> ((Stage) btnCancelar.getScene().getWindow()).close());

        botoes.getChildren().addAll(btnCadastrar, btnCancelar);

        formulario.getChildren().addAll(
            lblTitulo,
            separador,
            lblTipo, cbTipoUsuario,
            lblNome, txtNome,
            lblCPF, txtCPF,
            lblEmail, txtEmail,
            lblSenha, txtSenha,
            lblConfirmar, txtConfirmarSenha,
            lblTurma, cbTurma,
            botoes
        );

        root.setCenter(formulario);

        return root;
    }

    private TextField criarCampoTexto(String prompt) {
        TextField campo = new TextField();
        campo.setPromptText(prompt);
        campo.setPrefHeight(35);
        campo.setMaxWidth(Double.MAX_VALUE);
        return campo;
    }

    private PasswordField criarCampoSenha(String prompt) {
        PasswordField campo = new PasswordField();
        campo.setPromptText(prompt);
        campo.setPrefHeight(35);
        campo.setMaxWidth(Double.MAX_VALUE);
        return campo;
    }

    private Label criarLabel(String texto) {
        Label label = new Label(texto);
        label.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        label.setTextFill(Color.web("#2c3e50"));
        return label;
    }

    private void cadastrarUsuario() {
        try {
            String nome = txtNome.getText().trim();
            String cpf = txtCPF.getText().trim();
            String email = txtEmail.getText().trim();
            String senha = txtSenha.getText();
            String confirmar = txtConfirmarSenha.getText();
            TipoUsuario tipo = cbTipoUsuario.getValue();

            if (nome.isEmpty() || tipo == null) {
                mostrarAlerta("Campos obrigatórios", "Preencha nome e tipo de usuário.", Alert.AlertType.WARNING);
                return;
            }

            // Validações diferenciadas por tipo
            if (tipo == TipoUsuario.PROFESSOR) {
                if (cpf.isEmpty() || email.isEmpty()) {
                    mostrarAlerta("Campos obrigatórios", "Para professor, CPF e Email são obrigatórios.", Alert.AlertType.WARNING);
                    return;
                }
                // senha automática para professor
                senha = "123456";
                confirmar = "123456";
            } else {
                // Aluno: senha pode ser opcional (campo livre)
                if (!senha.equals(confirmar)) {
                    mostrarAlerta("Erro", "As senhas não coincidem.", Alert.AlertType.ERROR);
                    return;
                }
            }

            Usuario usuario = new Usuario(nome, cpf, email, senha, tipo);
            boolean inseriu = usuarioDAO.inserir(usuario);

            if (!inseriu) {
                mostrarAlerta("Erro", "Não foi possível cadastrar o usuário.", Alert.AlertType.ERROR);
                return;
            }

            // Se for Aluno, cria também registro em alunos e associa à turma selecionada
            if (tipo == TipoUsuario.ALUNO) {
                try {
                    br.amparo.gestaoturma.model.Aluno aluno = new br.amparo.gestaoturma.model.Aluno(nome, 0, 0.0);
                    int alunoId = alunoDAO.inserirRetornandoId(aluno);
                    Turma selecionada = cbTurma.getValue();
                    if (alunoId > 0 && selecionada != null) {
                        turmaDAO.inserirAlunoTurma(selecionada.id(), alunoId);
                    }
                } catch (Exception ex) {
                    // Não interrompe o fluxo principal de cadastro de usuário
                    System.err.println("⚠️ Aviso: não foi possível criar registro de aluno: " + ex.getMessage());
                }
            }

            mostrarAlerta("Sucesso", "Usuário cadastrado com sucesso!", Alert.AlertType.INFORMATION);
            ((Stage) txtNome.getScene().getWindow()).close();

        } catch (Exception e) {
            mostrarAlerta("Erro", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void mostrarAlerta(String titulo, String msg, Alert.AlertType tipo) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
