package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.AlunoDAO;
import br.amparo.gestaoturma.dao.TurmaDAO;
import br.amparo.gestaoturma.model.Aluno;
import br.amparo.gestaoturma.model.Turma;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.List;
import java.util.Optional;
import javafx.scene.Node;

/**
 * Tela para criar e gerenciar turmas e visualizar alunos por turma.
 */
public class TelaTurma extends Application {

    private TurmaDAO turmaDAO;
    private AlunoDAO alunoDAO;

    private ListView<Turma> listaTurmasView;
    private ObservableList<Turma> turmasObservable;

    private TableView<Aluno> tabelaAlunosTurma;
    private ObservableList<Aluno> alunosObservable;

    @Override
    public void start(Stage stage) {
        turmaDAO = new TurmaDAO();
        alunoDAO = new AlunoDAO();

        turmasObservable = FXCollections.observableArrayList();
        alunosObservable = FXCollections.observableArrayList();

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        root.setLeft(criarPainelTurmas());
        root.setCenter(criarPainelAlunos());

        Scene scene = new Scene(root, 900, 500);
        stage.setTitle("Gerenciar Turmas");
        stage.setScene(scene);
        stage.show();

        carregarTurmas();
    }

    private VBox criarPainelTurmas() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(10));
        painel.setPrefWidth(260);

        Label titulo = new Label("📚 Turmas");
        titulo.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        listaTurmasView = new ListView<>();
        listaTurmasView.setItems(turmasObservable);
        listaTurmasView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Turma item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.nome());
            }
        });

        Button btnNova = new Button("➕ Nova Turma");
        btnNova.setMaxWidth(Double.MAX_VALUE);
        btnNova.setOnAction(e -> criarNovaTurma());

        Button btnEditarTurma = new Button("✏️ Editar Turma");
        btnEditarTurma.setMaxWidth(Double.MAX_VALUE);
        btnEditarTurma.setOnAction(e -> editarTurma());

        Button btnAssociar = new Button("➕ Adicionar Aluno");
        btnAssociar.setMaxWidth(Double.MAX_VALUE);
        btnAssociar.setOnAction(e -> associarAlunoSelecionado());

        Button btnRemover = new Button("🗑️ Remover Aluno");
        btnRemover.setMaxWidth(Double.MAX_VALUE);
        btnRemover.setOnAction(e -> removerAlunoSelecionado());

        listaTurmasView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) carregarAlunosDaTurma(newV);
        });

        painel.getChildren().addAll(titulo, listaTurmasView, btnNova, btnEditarTurma, btnAssociar, btnRemover);
        return painel;
    }

    private VBox criarPainelAlunos() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(10));

        Label titulo = new Label("👨‍🎓 Alunos da Turma");
        titulo.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        tabelaAlunosTurma = new TableView<>();
        tabelaAlunosTurma.setItems(alunosObservable);

        TableColumn<Aluno, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().id()));
        colId.setPrefWidth(60);

        TableColumn<Aluno, String> colNome = new TableColumn<>("Nome");
        colNome.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().nome()));
        colNome.setPrefWidth(300);

        TableColumn<Aluno, Double> colNota = new TableColumn<>("Nota");
        colNota.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().nota()));
        colNota.setPrefWidth(80);

        tabelaAlunosTurma.getColumns().addAll(colId, colNome, colNota);

        painel.getChildren().addAll(titulo, tabelaAlunosTurma);
        VBox.setVgrow(tabelaAlunosTurma, Priority.ALWAYS);
        return painel;
    }

    private void carregarTurmas() {
        turmasObservable.clear();
        List<Turma> t = turmaDAO.listarTodos();
        turmasObservable.addAll(t);
    }

    private void carregarAlunosDaTurma(Turma turma) {
        if (turma == null) return;
        alunosObservable.clear();
        List<Aluno> a = turmaDAO.listarAlunosPorTurma(turma.id());
        alunosObservable.addAll(a);
    }

    private void criarNovaTurma() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Nova Turma");
        dialog.setHeaderText("Criar nova turma");
        ButtonType criar = new ButtonType("Criar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(criar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nomeField = new TextField();
        nomeField.setPromptText("Nome da turma");
        TextArea descField = new TextArea();
        descField.setPromptText("Descrição (opcional)");
        descField.setPrefRowCount(3);

        grid.add(new Label("Nome:"), 0, 0);
        grid.add(nomeField, 1, 0);
        grid.add(new Label("Descrição:"), 0, 1);
        grid.add(descField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> btn == criar ? ButtonType.OK : null);
        dialog.showAndWait().ifPresent(res -> {
            String nome = nomeField.getText() == null ? "" : nomeField.getText().trim();
            String desc = descField.getText() == null ? "" : descField.getText().trim();
            if (nome.isEmpty()) return;
            Turma t = new Turma(nome, desc);
            if (turmaDAO.inserir(t)) carregarTurmas();
        });
    }

    private void editarTurma() {
        Turma selecionada = listaTurmasView.getSelectionModel().getSelectedItem();
        if (selecionada == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Editar Turma");
        dialog.setHeaderText("Editar turma: " + selecionada.nome());
        ButtonType salvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nomeField = new TextField(selecionada.nome());
        TextArea descField = new TextArea(selecionada.descricao());
        descField.setPrefRowCount(3);

        grid.add(new Label("Nome:"), 0, 0);
        grid.add(nomeField, 1, 0);
        grid.add(new Label("Descrição:"), 0, 1);
        grid.add(descField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Node botaoSalvar = dialog.getDialogPane().lookupButton(salvar);
        botaoSalvar.setDisable(nomeField.getText().trim().isEmpty());
        nomeField.textProperty().addListener((o, oldV, newV) -> botaoSalvar.setDisable(newV.trim().isEmpty()));

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == salvar) {
            String novoNome = nomeField.getText().trim();
            String novaDesc = descField.getText().trim();
            Turma atualizada = new Turma(selecionada.id(), novoNome, novaDesc);
            if (turmaDAO.atualizar(atualizada)) carregarTurmas();
        }
    }

    private void associarAlunoSelecionado() {
        Turma turma = listaTurmasView.getSelectionModel().getSelectedItem();
        if (turma == null) return;

        // Seleciona aluno dentre todos os alunos
        List<Aluno> todos = alunoDAO.listarTodos();
        List<String> nomes = todos.stream().map(Aluno::nome).toList();
        ChoiceDialog<String> dialog = new ChoiceDialog<>(null, nomes);
        dialog.setTitle("Adicionar Aluno");
        dialog.setHeaderText("Selecione um aluno para adicionar à turma");
        dialog.setContentText("Aluno:");

        dialog.showAndWait().ifPresent(nomeSel -> {
            if (nomeSel != null && !nomeSel.isBlank()) {
                Aluno aluno = todos.stream().filter(a -> a.nome().equals(nomeSel)).findFirst().orElse(null);
                if (aluno != null) {
                    turmaDAO.inserirAlunoTurma(turma.id(), aluno.id());
                    carregarAlunosDaTurma(turma);
                }
            }
        });
    }

    private void removerAlunoSelecionado() {
        Turma turma = listaTurmasView.getSelectionModel().getSelectedItem();
        Aluno aluno = tabelaAlunosTurma.getSelectionModel().getSelectedItem();
        if (turma == null || aluno == null) return;
        turmaDAO.removerAlunoTurma(turma.id(), aluno.id());
        carregarAlunosDaTurma(turma);
    }
}
