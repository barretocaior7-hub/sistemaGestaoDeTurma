package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.UsuarioDAO;
import br.amparo.gestaoturma.model.TipoUsuario;
import br.amparo.gestaoturma.model.Usuario;
import br.amparo.gestaoturma.model.Aluno;
import br.amparo.gestaoturma.dao.AlunoDAO;
import br.amparo.gestaoturma.dao.NotaDAO;
import br.amparo.gestaoturma.dao.DisciplinaDAO;
import br.amparo.gestaoturma.model.Disciplina;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;
import java.text.Normalizer;
import br.amparo.gestaoturma.util.EventBus;
import br.amparo.gestaoturma.dao.AlunoDisciplinaDAO;

/**
 * Tela de Gerenciamento de Usuários (apenas Coordenadores).
 * 
 * @author Professor de Informática
 * @version 2.0
 */
public class TelaGerenciarUsuarios extends Application {
    
    private TableView<Usuario> tabelaUsuarios;
    private ObservableList<Usuario> usuariosObservable;
    private UsuarioDAO usuarioDAO;

    // Tabela de alunos separada para mostrar id/nome/idade/nota
    private TableView<Aluno> tabelaAlunosGerenciamento;
    private ObservableList<Aluno> alunosObservable;
    private AlunoDAO alunoDAO;
    private NotaDAO notaDAO;
    private DisciplinaDAO disciplinaDAO;
    private AlunoDisciplinaDAO alunoDisciplinaDAO;

    private VBox painelTabelaUsuarios;
    private VBox painelTabelaAlunos;
    
    private Label lblTotalAlunos;
    private Label lblTotalProfessores;
    private Label lblTotalCoordenadores;
    
    
    
    public static void main(String[] args) {
        launch(args);
    }
    
    @Override
    public void start(Stage stage) {
        this.usuarioDAO = new UsuarioDAO();
        this.usuariosObservable = FXCollections.observableArrayList();
        this.alunoDAO = new AlunoDAO();
        this.notaDAO = new NotaDAO();
        this.disciplinaDAO = new DisciplinaDAO();
        this.alunoDisciplinaDAO = new AlunoDisciplinaDAO();
        this.alunosObservable = FXCollections.observableArrayList();
        
        stage.setTitle("Gerenciamento de Usuários");
        stage.setWidth(900);
        stage.setHeight(600);
        
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f5f5f5;");
        
        root.setTop(criarCabecalho());
        painelTabelaUsuarios = criarPainelTabela();
        root.setCenter(painelTabelaUsuarios);
        root.setRight(criarPainelEstatisticas());
        root.setBottom(criarRodape());
        
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
        
        carregarUsuarios();

        // registra listener para atualizar quando disciplinas ou notas forem alteradas
        EventBus.addListener(event -> {
            if ("disciplinas_atualizadas".equals(event) || "notas_atualizadas".equals(event)) {
                Platform.runLater(() -> {
                    carregarUsuarios();
                    carregarAlunosGerenciamento();
                    if (tabelaUsuarios != null) tabelaUsuarios.refresh();
                    if (tabelaAlunosGerenciamento != null) tabelaAlunosGerenciamento.refresh();
                });
            }
        });
    }
    
    private VBox criarCabecalho() {
        VBox cabecalho = new VBox(5);
        cabecalho.setAlignment(Pos.CENTER);
        cabecalho.setPadding(new Insets(15));
        cabecalho.setStyle("-fx-background-color: #e74c3c;");
        
        Label titulo = new Label("👥 Gerenciamento de Usuários");
        titulo.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        titulo.setTextFill(Color.WHITE);
        
        Label subtitulo = new Label("Área Restrita - Apenas Coordenadores");
        subtitulo.setFont(Font.font("Arial", 12));
        subtitulo.setTextFill(Color.web("#ecf0f1"));
        
        cabecalho.getChildren().addAll(titulo, subtitulo);
        return cabecalho;
    }
    
    private VBox criarPainelTabela() {
        VBox painel = new VBox(15);
        painel.setPadding(new Insets(20));
        painel.setStyle("-fx-background-color: white;");
        
        Label lblTitulo = new Label("📋 Usuários Cadastrados");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        
        // Tabela
        tabelaUsuarios = new TableView<>();
        tabelaUsuarios.setItems(usuariosObservable);
        
        TableColumn<Usuario, Integer> colunaId = new TableColumn<>("ID");
        colunaId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().id())
        );
        colunaId.setPrefWidth(60);

        TableColumn<Usuario, String> colunaNome = new TableColumn<>("Nome");
        colunaNome.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().nome())
        );
        colunaNome.setPrefWidth(300);

        TableColumn<Usuario, Integer> colunaIdade = new TableColumn<>("Idade");
        colunaIdade.setCellValueFactory(cellData -> {
            Usuario u = cellData.getValue();
            Aluno encontrado = alunoDAO.listarTodos().stream()
                .filter(a -> nomesCoincidem(a.nome(), u.nome()))
                .findFirst().orElse(null);
            Integer idade = encontrado != null ? encontrado.idade() : null;
            return new javafx.beans.property.SimpleObjectProperty<>(idade);
        });
        colunaIdade.setPrefWidth(80);

        TableColumn<Usuario, Double> colunaNota = new TableColumn<>("Nota");
        colunaNota.setCellValueFactory(cellData -> {
            Usuario u = cellData.getValue();
            Aluno encontrado = alunoDAO.listarTodos().stream()
                .filter(a -> nomesCoincidem(a.nome(), u.nome()))
                .findFirst().orElse(null);
            if (encontrado != null) {
                double media = calcularMediaBoletim(encontrado.id());
                return new javafx.beans.property.SimpleObjectProperty<>(media);
            }
            return new javafx.beans.property.SimpleObjectProperty<>(null);
        });
        colunaNota.setPrefWidth(100);

        TableColumn<Usuario, String> colunaStatus = new TableColumn<>("Status");
        colunaStatus.setCellValueFactory(cellData -> {
            Usuario u = cellData.getValue();
            Aluno encontrado = alunoDAO.listarTodos().stream()
                .filter(a -> nomesCoincidem(a.nome(), u.nome()))
                .findFirst().orElse(null);
            if (encontrado != null) {
                double media = calcularMediaBoletim(encontrado.id());
                String status = media >= 6.0 ? "Aprovado" : "Reprovado";
                return new javafx.beans.property.SimpleStringProperty(status);
            }
            return new javafx.beans.property.SimpleStringProperty("-");
        });

        colunaStatus.setCellFactory(col -> new TableCell<>() {
            private final Label box = new Label();
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                } else if (status.equalsIgnoreCase("Aprovado")) {
                    box.setText("Aprovado");
                    box.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-padding: 4 8; -fx-background-radius: 6;");
                    setGraphic(box);
                    setText(null);
                } else if (status.equalsIgnoreCase("Reprovado")) {
                    box.setText("Reprovado");
                    box.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 4 8; -fx-background-radius: 6;");
                    setGraphic(box);
                    setText(null);
                } else {
                    box.setText("-");
                    box.setStyle("-fx-background-color: transparent; -fx-text-fill: #7f8c8d;");
                    setGraphic(box);
                    setText(null);
                }
            }
        });
        colunaStatus.setPrefWidth(120);

        tabelaUsuarios.getColumns().addAll(colunaId, colunaNome, colunaIdade, colunaNota, colunaStatus);
        
        // Filtros
        HBox filtrosBox = new HBox(10);
        filtrosBox.setAlignment(Pos.CENTER);
        
        Label lblFiltro = new Label("Filtrar por:");
        
        Button btnTodos = new Button("Todos");
        btnTodos.setOnAction(e -> carregarUsuarios());
        
        Button btnAlunos = new Button("Alunos");
        btnAlunos.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white;");
        btnAlunos.setOnAction(e -> filtrarPorTipo(TipoUsuario.ALUNO));
        
        Button btnProfessores = new Button("Professores");
        btnProfessores.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
        btnProfessores.setOnAction(e -> filtrarPorTipo(TipoUsuario.PROFESSOR));
        
        Button btnCoordenadores = new Button("Coordenadores");
        btnCoordenadores.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        btnCoordenadores.setOnAction(e -> filtrarPorTipo(TipoUsuario.COORDENADOR));
        
        filtrosBox.getChildren().addAll(lblFiltro, btnTodos, btnAlunos, btnProfessores, btnCoordenadores);
        
        // Botões de ação
        HBox botoesBox = new HBox(10);
        botoesBox.setAlignment(Pos.CENTER);
        
        Button btnAtualizar = new Button("🔄 Atualizar");
        btnAtualizar.setOnAction(e -> carregarUsuarios());
        
        Button btnAtivarDesativar = new Button("🔓 Ativar/Desativar");
        btnAtivarDesativar.setOnAction(e -> ativarDesativarUsuario());
        
        Button btnExcluir = new Button("🗑️ Excluir");
        btnExcluir.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        btnExcluir.setOnAction(e -> excluirUsuario());
        
        Button btnNovoCadastro = new Button("➕ Novo Usuário");
        btnNovoCadastro.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold;");
        btnNovoCadastro.setOnAction(e -> abrirCadastro());
        
        botoesBox.getChildren().addAll(btnAtualizar, btnAtivarDesativar, btnExcluir, btnNovoCadastro);
        
        painel.getChildren().addAll(lblTitulo, filtrosBox, tabelaUsuarios, botoesBox);
        VBox.setVgrow(tabelaUsuarios, Priority.ALWAYS);
        
        return painel;
    }

    

    /**
     * Cria painel com tabela de alunos (id, nome, idade, nota) para gerenciamento.
     */
    private VBox criarPainelTabelaAlunos() {
        VBox painel = new VBox(15);
        painel.setPadding(new Insets(20));
        painel.setStyle("-fx-background-color: white;");
        
        Label lblTitulo = new Label("📋 Alunos Cadastrados");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        tabelaAlunosGerenciamento = new TableView<>();
        tabelaAlunosGerenciamento.setItems(alunosObservable);

        TableColumn<Aluno, Integer> colunaId = new TableColumn<>("ID");
        colunaId.setCellValueFactory(cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().id()));
        colunaId.setPrefWidth(50);

        TableColumn<Aluno, String> colunaNome = new TableColumn<>("Nome");
        colunaNome.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().nome()));
        colunaNome.setPrefWidth(250);

        TableColumn<Aluno, Integer> colunaIdade = new TableColumn<>("Idade");
        colunaIdade.setCellValueFactory(cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().idade()));
        colunaIdade.setPrefWidth(80);

        TableColumn<Aluno, Double> colunaNota = new TableColumn<>("Nota");
        colunaNota.setCellValueFactory(cellData -> {
            Aluno a = cellData.getValue();
            double media = calcularMediaBoletim(a.id());
            return new javafx.beans.property.SimpleObjectProperty<>(media);
        });
        colunaNota.setPrefWidth(80);

        TableColumn<Aluno, String> colunaStatus = new TableColumn<>("Status");
        colunaStatus.setCellValueFactory(cellData -> {
            Aluno a = cellData.getValue();
            double media = calcularMediaBoletim(a.id());
            String status = media >= 6.0 ? "Aprovado" : "Reprovado";
            return new javafx.beans.property.SimpleStringProperty(status);
        });
        colunaStatus.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button();
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                } else if (status.equalsIgnoreCase("Aprovado")) {
                    btn.setText("Aprovado");
                    btn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6;");
                    btn.setDisable(true);
                    setGraphic(btn);
                    setText(null);
                } else if (status.equalsIgnoreCase("Reprovado")) {
                    btn.setText("Reprovado");
                    btn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6;");
                    btn.setDisable(true);
                    setGraphic(btn);
                    setText(null);
                } else {
                    btn.setText("-");
                    btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #7f8c8d;");
                    btn.setDisable(true);
                    setGraphic(btn);
                    setText(null);
                }
            }
        });
        colunaStatus.setPrefWidth(120);

        tabelaAlunosGerenciamento.getColumns().addAll(colunaId, colunaNome, colunaIdade, colunaNota, colunaStatus);

        // Botões para tabela de alunos
        HBox botoesBox = new HBox(10);
        botoesBox.setAlignment(Pos.CENTER);

        Button btnAtualizar = new Button("🔄 Atualizar");
        btnAtualizar.setOnAction(e -> carregarAlunosGerenciamento());

        Button btnVoltar = new Button("⬅️ Voltar");
        btnVoltar.setOnAction(e -> ((BorderPane) btnVoltar.getScene().getRoot()).setCenter(painelTabelaUsuarios));

        botoesBox.getChildren().addAll(btnAtualizar, btnVoltar);

        painel.getChildren().addAll(lblTitulo, tabelaAlunosGerenciamento, botoesBox);
        VBox.setVgrow(tabelaAlunosGerenciamento, Priority.ALWAYS);

        return painel;
    }

    // Normaliza e compara nomes para reduzir falsos negativos (remove acentos, lower-case, trim)
    private boolean nomesCoincidem(String nomeAluno, String nomeUsuario) {
        if (nomeAluno == null || nomeUsuario == null) return false;
        String a = normalize(nomeAluno);
        String b = normalize(nomeUsuario);
        if (a.equals(b)) return true;
        // tenta contains como fallback (nome parcial)
        return a.contains(b) || b.contains(a);
    }

    private String normalize(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "");
        return n.toLowerCase().trim();
    }

    // Calcula a média do boletim para um aluno usando notas salvas
    private double calcularMediaBoletim(int alunoId) {
        try {
            Map<Integer, Double[]> mapa = notaDAO.carregarNotasParaAluno(alunoId);
            List<Disciplina> todas = disciplinaDAO.listarTodos();
            java.util.List<Integer> selecionadas = alunoDisciplinaDAO.listarDisciplinasParaAluno(alunoId);
            List<Disciplina> disciplinas;
            if (selecionadas != null && !selecionadas.isEmpty()) {
                disciplinas = new java.util.ArrayList<>();
                for (Disciplina d : todas) {
                    if (selecionadas.contains(d.id())) disciplinas.add(d);
                }
            } else {
                disciplinas = todas;
            }
            if (disciplinas.isEmpty()) return 0.0;
            double soma = 0.0;
            int count = 0;
            for (Disciplina d : disciplinas) {
                Double[] g = mapa.getOrDefault(d.id(), new Double[]{0.0,0.0,0.0});
                double u1 = g[0] == null ? 0.0 : g[0];
                double u2 = g[1] == null ? 0.0 : g[1];
                double u3 = g[2] == null ? 0.0 : g[2];
                double media = (u1 + u2 + u3) / 3.0;
                soma += media;
                count++;
            }
            if (count == 0) return 0.0;
            return Math.round((soma / count) * 100.0) / 100.0;
        } catch (Exception e) {
            System.err.println("✗ Erro ao calcular média do boletim: " + e.getMessage());
            return 0.0;
        }
    }
    
    private VBox criarPainelEstatisticas() {
        VBox painel = new VBox(15);
        painel.setPadding(new Insets(20));
        painel.setPrefWidth(220);
        painel.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-width: 0 0 0 1;");
        
        Label lblTitulo = new Label("📊 Estatísticas");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        
        VBox boxAlunos = criarBoxEstatistica("👨‍🎓 Alunos", "#27ae60");
        lblTotalAlunos = (Label) ((VBox) boxAlunos.getChildren().get(1)).getChildren().get(0);
        
        VBox boxProfessores = criarBoxEstatistica("👨‍🏫 Professores", "#3498db");
        lblTotalProfessores = (Label) ((VBox) boxProfessores.getChildren().get(1)).getChildren().get(0);
        
        VBox boxCoordenadores = criarBoxEstatistica("👔 Coordenadores", "#e74c3c");
        lblTotalCoordenadores = (Label) ((VBox) boxCoordenadores.getChildren().get(1)).getChildren().get(0);
        
        painel.getChildren().addAll(
            lblTitulo,
            new Separator(),
            boxAlunos,
            boxProfessores,
            boxCoordenadores
        );
        
        return painel;
    }
    
    private VBox criarBoxEstatistica(String titulo, String cor) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: " + cor + "; -fx-background-radius: 5;");
        
        Label lblTitulo = new Label(titulo);
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        lblTitulo.setTextFill(Color.WHITE);
        
        VBox boxValor = new VBox();
        Label lblValor = new Label("0");
        lblValor.setFont(Font.font("Arial", FontWeight.BOLD, 28));
        lblValor.setTextFill(Color.WHITE);
        boxValor.getChildren().add(lblValor);
        boxValor.setAlignment(Pos.CENTER);
        
        box.getChildren().addAll(lblTitulo, boxValor);
        return box;
    }
    
    private HBox criarRodape() {
        HBox rodape = new HBox();
        rodape.setAlignment(Pos.CENTER);
        rodape.setPadding(new Insets(10));
        rodape.setStyle("-fx-background-color: #34495e;");
        
        Label lblRodape = new Label("Gerenciamento de Usuários - Acesso Restrito");
        lblRodape.setTextFill(Color.WHITE);
        lblRodape.setFont(Font.font("Arial", 11));
        
        rodape.getChildren().add(lblRodape);
        return rodape;
    }
    
    private void carregarUsuarios() {
        List<Usuario> usuarios = usuarioDAO.listarTodos();
        usuariosObservable.clear();
        usuariosObservable.addAll(usuarios);
        atualizarEstatisticas();
    }

    private void carregarAlunosGerenciamento() {
        List<Aluno> alunos = alunoDAO.listarTodos();
        alunosObservable.clear();
        alunosObservable.addAll(alunos);
    }
    
    private void filtrarPorTipo(TipoUsuario tipo) {
        List<Usuario> usuarios = usuarioDAO.listarPorTipo(tipo);
        usuariosObservable.clear();
        usuariosObservable.addAll(usuarios);
    }
    
    private void atualizarEstatisticas() {
        lblTotalAlunos.setText(String.valueOf(usuarioDAO.contarPorTipo(TipoUsuario.ALUNO)));
        lblTotalProfessores.setText(String.valueOf(usuarioDAO.contarPorTipo(TipoUsuario.PROFESSOR)));
        lblTotalCoordenadores.setText(String.valueOf(usuarioDAO.contarPorTipo(TipoUsuario.COORDENADOR)));
    }
    
    private void ativarDesativarUsuario() {
        Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta("Selecione um Usuário", "Por favor, selecione um usuário na tabela.", Alert.AlertType.WARNING);
            return;
        }
        
        String acao = selecionado.ativo() ? "desativar" : "ativar";
        
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar Ação");
        confirmacao.setHeaderText("Deseja " + acao + " o usuário " + selecionado.nome() + "?");
        
        if (confirmacao.showAndWait().get() == ButtonType.OK) {
            Usuario atualizado = new Usuario(
                selecionado.id(),
                selecionado.nome(),
                selecionado.cpf(),
                selecionado.email(),
                selecionado.senha(),
                selecionado.tipoUsuario(),
                !selecionado.ativo()
            );
            
            if (usuarioDAO.atualizar(atualizado)) {
                mostrarAlerta("Sucesso!", "Usuário " + acao + "do com sucesso!", Alert.AlertType.INFORMATION);
                carregarUsuarios();
            }
        }
    }
    
    private void excluirUsuario() {
        Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta("Selecione um Usuário", "Por favor, selecione um usuário na tabela.", Alert.AlertType.WARNING);
            return;
        }
        
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar Exclusão");
        confirmacao.setHeaderText("Excluir " + selecionado.nome() + "?");
        confirmacao.setContentText("Esta ação não pode ser desfeita!");
        
        if (confirmacao.showAndWait().get() == ButtonType.OK) {
            if (usuarioDAO.deletar(selecionado.id())) {
                mostrarAlerta("Sucesso!", "Usuário excluído!", Alert.AlertType.INFORMATION);
                carregarUsuarios();
            }
        }
    }
    
    private void abrirCadastro() {
        try {
            TelaCadastroUsuario tela = new TelaCadastroUsuario();
            Stage stage = new Stage();
            tela.start(stage);
            stage.setOnHiding(e -> carregarUsuarios());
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
