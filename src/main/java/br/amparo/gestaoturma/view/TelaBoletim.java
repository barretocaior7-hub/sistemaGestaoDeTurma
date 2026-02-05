package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.AlunoDAO;
import br.amparo.gestaoturma.dao.DisciplinaDAO;
import br.amparo.gestaoturma.dao.NotaDAO;
import br.amparo.gestaoturma.model.Aluno;
import br.amparo.gestaoturma.model.Disciplina;
import br.amparo.gestaoturma.util.SessaoUsuario;
import br.amparo.gestaoturma.model.Usuario;
import br.amparo.gestaoturma.model.TipoUsuario;

import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.util.converter.DoubleStringConverter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.io.IOException;
import java.util.*;
import br.amparo.gestaoturma.util.EventBus;
import java.util.stream.Collectors;

/**
 * Tela de Boletim Escolar
 * Regras de acesso: ALUNO (visualizar), PROFESSOR/COORDENADOR (editar)
 */
public class TelaBoletim extends Application {

    private Stage primaryStage;
    private AlunoDAO alunoDAO = new AlunoDAO();
    private DisciplinaDAO disciplinaDAO = new DisciplinaDAO();
    private NotaDAO notaDAO = new NotaDAO();
    private br.amparo.gestaoturma.dao.AlunoDisciplinaDAO alunoDisciplinaDAO = new br.amparo.gestaoturma.dao.AlunoDisciplinaDAO();
    private br.amparo.gestaoturma.dao.TurmaDAO turmaDAO = new br.amparo.gestaoturma.dao.TurmaDAO();

    private ComboBox<Aluno> cbAlunos;
    private Label lblNome;
    private Label lblId;
    private Label lblTurma;

    private TableView<GradeRow> tabela;
    private ObservableList<GradeRow> linhas = FXCollections.observableArrayList();

    private Label lblMediaFinal;
    private Button btnSalvar;
    private Button btnPdf;
    private Button btnEditar;
    private Button btnSelecionarDisciplinas;

    private Usuario usuarioLogado = SessaoUsuario.getInstancia().getUsuarioLogado();

    // Dados temporários de notas por aluno+disciplina
    private Map<Integer, Map<Integer, Double[]>> notasDB = new HashMap<>();

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("Boletim Escolar");
        stage.setWidth(800);
        stage.setHeight(600);

        Scene scene = new Scene(criarLayout());
        stage.setScene(scene);
        configurarPermissoes();
        carregarDados();
        stage.show();
    }

    // Abre diálogo modal para editar as notas do aluno selecionado
    private void abrirDialogEditarNotas() {
        Aluno sel = cbAlunos.getValue();
        if (sel == null) { mostrarAlerta("Erro", "Nenhum aluno selecionado."); return; }
        if (!(SessaoUsuario.getInstancia().isProfessor() || SessaoUsuario.getInstancia().isCoordenador())) {
            mostrarAlerta("Permissão", "Você não tem permissão para editar notas.");
            return;
        }

        Stage dialog = new Stage();
        dialog.setTitle("Editar Notas - " + sel.nome());
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(6);
        grid.setPadding(new Insets(10));

        List<Disciplina> disciplinas = disciplinaDAO.listarTodos();
        Map<Integer, Double[]> mapa = notaDAO.carregarNotasParaAluno(sel.id());
        // se o aluno tiver disciplinas selecionadas, filtra pela seleção
        java.util.List<Integer> selec = alunoDisciplinaDAO.listarDisciplinasParaAluno(sel.id());
        if (selec != null && !selec.isEmpty()) {
            disciplinas = disciplinas.stream().filter(d -> selec.contains(d.id())).toList();
        }
        Map<Integer, TextField[]> camposPorDisc = new HashMap<>();

        // cabeçalho
        grid.add(new Label("Disciplina"), 0, 0);
        grid.add(new Label("U1"), 1, 0);
        grid.add(new Label("U2"), 2, 0);
        grid.add(new Label("U3"), 3, 0);

        int row = 1;
        for (Disciplina d : disciplinas) {
            Double[] vals = mapa.getOrDefault(d.id(), new Double[]{0.0,0.0,0.0});
            TextField f1 = new TextField(String.format("%.2f", vals[0] == null ? 0.0 : vals[0]));
            TextField f2 = new TextField(String.format("%.2f", vals[1] == null ? 0.0 : vals[1]));
            TextField f3 = new TextField(String.format("%.2f", vals[2] == null ? 0.0 : vals[2]));
            camposPorDisc.put(d.id(), new TextField[]{f1,f2,f3});
            grid.add(new Label(d.nome()), 0, row);
            grid.add(f1, 1, row);
            grid.add(f2, 2, row);
            grid.add(f3, 3, row);
            row++;
        }

        HBox botoes = new HBox(8);
        botoes.setAlignment(Pos.CENTER_RIGHT);
        Button salvar = new Button("Salvar");
        Button cancelar = new Button("Cancelar");

        salvar.setOnAction(evt -> {
            // valida e salva
            Map<Integer, Double[]> novoMapa = notaDAO.carregarNotasParaAluno(sel.id());
            if (novoMapa == null) novoMapa = new HashMap<>();
            for (Map.Entry<Integer, TextField[]> en : camposPorDisc.entrySet()) {
                Integer discId = en.getKey();
                TextField[] tfs = en.getValue();
                try {
                    double v1 = Double.parseDouble(tfs[0].getText().replace(',', '.'));
                    double v2 = Double.parseDouble(tfs[1].getText().replace(',', '.'));
                    double v3 = Double.parseDouble(tfs[2].getText().replace(',', '.'));
                    novoMapa.put(discId, new Double[]{v1, v2, v3});
                } catch (NumberFormatException ex) {
                    mostrarAlerta("Valor Inválido", "Insira números válidos para todas as notas.");
                    return;
                }
            }
            notaDAO.salvarNotasParaAluno(sel.id(), novoMapa);
            notasDB.put(sel.id(), novoMapa);
            // atualiza nota do aluno para média do boletim
            double novaNota = calcularMediaBoletim(sel.id());
            try {
                br.amparo.gestaoturma.model.Aluno existente = alunoDAO.buscarPorId(sel.id());
                if (existente != null) {
                    br.amparo.gestaoturma.model.Aluno atualizado = new br.amparo.gestaoturma.model.Aluno(existente.id(), existente.nome(), existente.idade(), novaNota);
                    alunoDAO.atualizar(atualizado);
                }
            } catch (Exception ex) {
                System.err.println("✗ Erro ao atualizar nota do aluno: " + ex.getMessage());
            }
            mostrarAluno(sel);
            dialog.close();
            br.amparo.gestaoturma.util.EventBus.fire("notas_atualizadas");
            mostrarAlerta("Sucesso", "Notas salvas com sucesso.");
        });

        cancelar.setOnAction(evt -> dialog.close());

        botoes.getChildren().addAll(cancelar, salvar);
        VBox box = new VBox(10, grid, botoes);
        box.setPadding(new Insets(10));

        Scene sc = new Scene(box);
        dialog.setScene(sc);
        dialog.initOwner(primaryStage);
        dialog.showAndWait();
    }

    // Abre diálogo para selecionar quais disciplinas o aluno estuda
    private void abrirDialogSelecionarDisciplinas() {
        Aluno sel = cbAlunos.getValue();
        if (sel == null) { mostrarAlerta("Erro", "Nenhum aluno selecionado."); return; }
        Stage dialog = new Stage();
        dialog.setTitle("Selecionar Disciplinas - " + sel.nome());
        VBox box = new VBox(8);
        box.setPadding(new Insets(10));

        List<Disciplina> todas = disciplinaDAO.listarTodos();
        java.util.List<Integer> marcadas = alunoDisciplinaDAO.listarDisciplinasParaAluno(sel.id());
        java.util.Map<Integer, CheckBox> map = new java.util.HashMap<>();

        // opção: aplicar seleção para todos os alunos da turma
        CheckBox cbAplicarTurma = new CheckBox("Aplicar a todos os alunos da turma");
        ComboBox<br.amparo.gestaoturma.model.Turma> cbTurma = new ComboBox<>();
        cbTurma.getItems().addAll(turmaDAO.listarTodos());
        cbTurma.setPromptText("Selecione a turma");
        cbTurma.setDisable(true);
        cbAplicarTurma.selectedProperty().addListener((obs, oldV, newV) -> cbTurma.setDisable(!newV));

        GridPane grid = new GridPane();
        grid.setHgap(8); grid.setVgap(6);
        int r = 0;
        for (Disciplina d : todas) {
            CheckBox cb = new CheckBox(d.nome());
            if (marcadas.contains(d.id())) cb.setSelected(true);
            map.put(d.id(), cb);
            grid.add(cb, r % 2, r / 2);
            r++;
        }

        HBox botoes = new HBox(8);
        botoes.setAlignment(Pos.CENTER_RIGHT);
        Button salvar = new Button("Salvar");
        Button cancelar = new Button("Cancelar");
            salvar.setOnAction(e -> {
            java.util.List<Integer> selecionadas = new java.util.ArrayList<>();
            for (java.util.Map.Entry<Integer, CheckBox> en : map.entrySet()) {
                if (en.getValue().isSelected()) selecionadas.add(en.getKey());
            }
            if (cbAplicarTurma.isSelected()) {
                br.amparo.gestaoturma.model.Turma turmaSel = cbTurma.getValue();
                if (turmaSel == null) {
                    mostrarAlerta("Erro", "Selecione a turma para aplicar.");
                    return;
                }
                    // conta quantos alunos serão afetados e pede confirmação
                    java.util.List<br.amparo.gestaoturma.model.Aluno> alunos = turmaDAO.listarAlunosPorTurma(turmaSel.id());
                    int n = alunos == null ? 0 : alunos.size();
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Confirmar aplicação");
                    confirm.setHeaderText(null);
                    confirm.setContentText("Esta ação irá aplicar as disciplinas para " + n + " alunos. Deseja continuar?");
                    Optional<ButtonType> resp = confirm.showAndWait();
                    if (!resp.isPresent() || resp.get() != ButtonType.OK) {
                        return;
                    }
                    // aplica para todos os alunos da turma
                    for (br.amparo.gestaoturma.model.Aluno a : alunos) {
                        alunoDisciplinaDAO.salvarDisciplinasParaAluno(a.id(), selecionadas);
                    }
            } else {
                alunoDisciplinaDAO.salvarDisciplinasParaAluno(sel.id(), selecionadas);
            }
            // atualizar UI e notificar outras janelas
            mostrarAluno(sel);
            dialog.close();
            EventBus.fire("disciplinas_atualizadas");
            mostrarAlerta("Sucesso", "Disciplinas atualizadas.");
        });
        cancelar.setOnAction(e -> dialog.close());
        botoes.getChildren().addAll(cancelar, salvar);

        HBox applyBox = new HBox(8, cbAplicarTurma, cbTurma);
        applyBox.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(new Label("Selecione as disciplinas que o aluno estuda:"), applyBox, grid, botoes);
        Scene sc = new Scene(box);
        dialog.setScene(sc);
        dialog.initOwner(primaryStage);
        dialog.showAndWait();
    }

    // criaLayout: monta UI
    public BorderPane criarLayout() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));

        VBox topo = new VBox(8);
        topo.setAlignment(Pos.CENTER_LEFT);

        HBox infoAluno = new HBox(10);
        infoAluno.setAlignment(Pos.CENTER_LEFT);

        cbAlunos = new ComboBox<>();
        cbAlunos.setPrefWidth(300);
        cbAlunos.valueProperty().addListener((obs, oldV, newV) -> mostrarAluno(newV));

        lblNome = new Label("Nome: ");
        lblId = new Label("ID: ");
        lblTurma = new Label("Turma: ");

        infoAluno.getChildren().addAll(new Label("Aluno:"), cbAlunos, lblId, lblNome, lblTurma);

        topo.getChildren().addAll(new Label("Boletim Escolar") {{ setFont(Font.font("Arial", FontWeight.BOLD, 16)); }}, infoAluno);
        root.setTop(topo);

        tabela = new TableView<>();
        tabela.setEditable(true);

        TableColumn<GradeRow, String> colDisc = new TableColumn<>("Disciplina");
        colDisc.setCellValueFactory(c -> c.getValue().disciplinaNomeProperty());
        colDisc.setPrefWidth(200);

        TableColumn<GradeRow, Double> colU1 = new TableColumn<>("Unidade 1");
        colU1.setCellValueFactory(c -> c.getValue().u1Property().asObject());
        colU1.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        colU1.setOnEditCommit(e -> { e.getRowValue().setU1(e.getNewValue()); atualizarMedias(); });

        TableColumn<GradeRow, Double> colU2 = new TableColumn<>("Unidade 2");
        colU2.setCellValueFactory(c -> c.getValue().u2Property().asObject());
        colU2.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        colU2.setOnEditCommit(e -> { e.getRowValue().setU2(e.getNewValue()); atualizarMedias(); });

        TableColumn<GradeRow, Double> colU3 = new TableColumn<>("Unidade 3");
        colU3.setCellValueFactory(c -> c.getValue().u3Property().asObject());
        colU3.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        colU3.setOnEditCommit(e -> { e.getRowValue().setU3(e.getNewValue()); atualizarMedias(); });

        TableColumn<GradeRow, Double> colMedia = new TableColumn<>("Média");
        colMedia.setCellValueFactory(c -> c.getValue().mediaProperty().asObject());
        colMedia.setPrefWidth(100);

        tabela.getColumns().addAll(colDisc, colU1, colU2, colU3, colMedia);
        tabela.setItems(linhas);

        VBox centro = new VBox(8, tabela);
        centro.setPadding(new Insets(8));
        root.setCenter(centro);

        // rodapé com média final e botões
        HBox rodape = new HBox(12);
        rodape.setAlignment(Pos.CENTER_RIGHT);

        lblMediaFinal = new Label("Média Final: 0.00");
        lblMediaFinal.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        btnSalvar = new Button("Salvar Alterações");
        btnSalvar.setOnAction(e -> salvarAlteracoes());

        btnEditar = new Button("Editar Notas");
        btnEditar.setOnAction(e -> abrirDialogEditarNotas());

        btnSelecionarDisciplinas = new Button("Selecionar Disciplinas");
        btnSelecionarDisciplinas.setOnAction(e -> abrirDialogSelecionarDisciplinas());

        btnPdf = new Button("Baixar Boletim (PDF)");
        btnPdf.setOnAction(e -> {
            try { gerarPdfBoletim(); } catch (IOException ex) { mostrarAlerta("Erro PDF", ex.getMessage()); }
        });

        rodape.getChildren().addAll(lblMediaFinal, btnSelecionarDisciplinas, btnEditar, btnSalvar, btnPdf);
        root.setBottom(rodape);

        return root;
    }

    // configurarPermissoes: habilita/desabilita edição
    public void configurarPermissoes() {
        boolean isAluno = SessaoUsuario.getInstancia().isAluno();
        boolean canEdit = SessaoUsuario.getInstancia().isProfessor() || SessaoUsuario.getInstancia().isCoordenador();

        tabela.setEditable(canEdit);
        btnSalvar.setVisible(canEdit);
        btnPdf.setVisible(true);

        // se for aluno, limitar cbAlunos ao próprio usuário
        if (isAluno && usuarioLogado != null) {
            // tentar localizar o Aluno correspondente pelo nome
            List<Aluno> todos = alunoDAO.listarTodos();
            Aluno encontrado = todos.stream().filter(a -> a.nome().equalsIgnoreCase(usuarioLogado.nome())).findFirst().orElse(null);
            if (encontrado != null) {
                cbAlunos.getItems().setAll(encontrado);
                cbAlunos.setValue(encontrado);
                cbAlunos.setDisable(true);
            }
        }
    }

    // carregarDados: popula lista de alunos e disciplinas; carrega notas temporárias
    public void carregarDados() {
        List<Aluno> todos = alunoDAO.listarTodos();
        cbAlunos.getItems().setAll(todos);

        // carregar notas do banco (se existirem), caso contrário inicializa zeros
        for (Aluno a : todos) {
            Map<Integer, Double[]> m = notaDAO.carregarNotasParaAluno(a.id());
            if (m == null || m.isEmpty()) {
                Map<Integer, Double[]> vazio = new HashMap<>();
                for (Disciplina d : disciplinaDAO.listarTodos()) {
                    vazio.put(d.id(), new Double[] {0.0, 0.0, 0.0});
                }
                notasDB.put(a.id(), vazio);
            } else {
                notasDB.put(a.id(), m);
            }
            System.out.println("[DEBUG] carregarDados: alunoId=" + a.id() + " notasLoaded=" + (m==null?0:m.size()));
        }

        if (!todos.isEmpty() && cbAlunos.getValue() == null) cbAlunos.setValue(todos.get(0));
    }

    private void mostrarAluno(Aluno a) {
        linhas.clear();
        if (a == null) return;
        System.out.println("[DEBUG] mostrarAluno chamado para id=" + a.id() + " nome=" + a.nome());
        lblNome.setText("Nome: " + a.nome());
        lblId.setText("ID: " + a.id());
        lblTurma.setText("Turma: -");

        Map<Integer, Double[]> mapa = notasDB.getOrDefault(a.id(), Collections.emptyMap());
        System.out.println("[DEBUG] notasDB.get("+a.id()+") size=" + mapa.size());
        List<Disciplina> disciplinas = disciplinaDAO.listarTodos();
        // se o aluno tiver disciplinas selecionadas, filtra a lista para exibir apenas elas
        java.util.List<Integer> selec = alunoDisciplinaDAO.listarDisciplinasParaAluno(a.id());
        if (selec != null && !selec.isEmpty()) {
            disciplinas = disciplinas.stream().filter(d -> selec.contains(d.id())).toList();
        }
        for (Disciplina d : disciplinas) {
            Double[] g = mapa.getOrDefault(d.id(), new Double[]{0.0,0.0,0.0});
            System.out.println("[DEBUG] disciplinaId="+d.id()+" nome="+d.nome()+" g={"+g[0]+","+g[1]+","+g[2]+"}");
            GradeRow gr = new GradeRow(d.id(), d.nome(), g[0], g[1], g[2]);
            linhas.add(gr);
        }
        atualizarMedias();
        // garante que a TableView atualize corretamente após trocar o aluno
        tabela.setItems(linhas);
        tabela.refresh();
    }

    private void atualizarMedias() {
        double somaMedias = 0;
        for (GradeRow r : linhas) {
            somaMedias += r.getMedia();
        }
        double mediaFinal = linhas.isEmpty() ? 0.0 : somaMedias / linhas.size();
        lblMediaFinal.setText(String.format("Média Final: %.2f", mediaFinal));
    }

    // Calcula a média final do boletim a partir das notas salvas no banco
    private double calcularMediaBoletim(int alunoId) {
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
        double somaMedias = 0.0;
        int count = 0;
        for (Disciplina d : disciplinas) {
            Double[] g = mapa.getOrDefault(d.id(), new Double[]{0.0,0.0,0.0});
            double u1 = g[0] == null ? 0.0 : g[0];
            double u2 = g[1] == null ? 0.0 : g[1];
            double u3 = g[2] == null ? 0.0 : g[2];
            double media = (u1 + u2 + u3) / 3.0;
            somaMedias += media;
            count++;
        }
        if (count == 0) return 0.0;
        double resultado = somaMedias / count;
        return Math.round(resultado * 100.0) / 100.0;
    }

    // salvarAlteracoes: persiste as notas no mapa temporário (poderia persistir em DB)
    public void salvarAlteracoes() {
        Aluno sel = cbAlunos.getValue();
        if (sel == null) { mostrarAlerta("Erro", "Nenhum aluno selecionado."); return; }
        if (!(SessaoUsuario.getInstancia().isProfessor() || SessaoUsuario.getInstancia().isCoordenador())) {
            mostrarAlerta("Permissão", "Você não tem permissão para salvar.");
            return;
        }
        Map<Integer, Double[]> mapa = notasDB.computeIfAbsent(sel.id(), k -> new HashMap<>());
        for (GradeRow r : linhas) {
            mapa.put(r.getDisciplinaId(), new Double[]{r.getU1(), r.getU2(), r.getU3()});
        }
        // persiste no banco
        notaDAO.salvarNotasParaAluno(sel.id(), mapa);
        // recarrega as notas do banco para garantir consistência
        Map<Integer, Double[]> recarregado = notaDAO.carregarNotasParaAluno(sel.id());
        if (recarregado != null) {
            notasDB.put(sel.id(), recarregado);
        }
        // atualiza nota do aluno para média do boletim
        double novaNota = calcularMediaBoletim(sel.id());
        try {
            br.amparo.gestaoturma.model.Aluno existente = alunoDAO.buscarPorId(sel.id());
            if (existente != null) {
                br.amparo.gestaoturma.model.Aluno atualizado = new br.amparo.gestaoturma.model.Aluno(existente.id(), existente.nome(), existente.idade(), novaNota);
                alunoDAO.atualizar(atualizado);
            }
        } catch (Exception ex) {
            System.err.println("✗ Erro ao atualizar nota do aluno: " + ex.getMessage());
        }
        // atualiza a visualização e notifica outras janelas
        mostrarAluno(sel);
        br.amparo.gestaoturma.util.EventBus.fire("notas_atualizadas");
        mostrarAlerta("Sucesso", "Notas salvas com sucesso.");
    }

    // gerarPdfBoletim: gera PDF simples usando PDFBox
    public void gerarPdfBoletim() throws IOException {
        Aluno sel = cbAlunos.getValue();
        if (sel == null) { mostrarAlerta("Erro", "Nenhum aluno selecionado."); return; }

        PDDocument doc = new PDDocument();
        PDPage page = new PDPage();
        doc.addPage(page);

        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.setFont(PDType1Font.HELVETICA_BOLD, 16);
            cs.beginText(); cs.newLineAtOffset(50, 750);
            cs.showText("Boletim Escolar"); cs.endText();

            cs.setFont(PDType1Font.HELVETICA, 12);
            cs.beginText(); cs.newLineAtOffset(50, 720);
            cs.showText("Aluno: " + sel.nome()); cs.endText();

            cs.beginText(); cs.newLineAtOffset(50, 700);
            cs.showText("ID: " + sel.id()); cs.endText();

            // tabela simples
            float y = 660;
            cs.setFont(PDType1Font.HELVETICA_BOLD, 12);
            cs.beginText(); cs.newLineAtOffset(50, y); cs.showText("Disciplina"); cs.endText();
            cs.beginText(); cs.newLineAtOffset(300, y); cs.showText("U1"); cs.endText();
            cs.beginText(); cs.newLineAtOffset(360, y); cs.showText("U2"); cs.endText();
            cs.beginText(); cs.newLineAtOffset(420, y); cs.showText("U3"); cs.endText();
            cs.beginText(); cs.newLineAtOffset(480, y); cs.showText("Média"); cs.endText();

            cs.setFont(PDType1Font.HELVETICA, 12);
            y -= 20;
            // recarrega notas do banco para garantir que o PDF mostre os valores atuais
            Map<Integer, Double[]> mapaNotas = notaDAO.carregarNotasParaAluno(sel.id());
            List<Disciplina> disciplinas = disciplinaDAO.listarTodos();
            for (Disciplina d : disciplinas) {
                Double[] g = mapaNotas.getOrDefault(d.id(), new Double[]{0.0,0.0,0.0});
                double u1 = g[0] == null ? 0.0 : g[0];
                double u2 = g[1] == null ? 0.0 : g[1];
                double u3 = g[2] == null ? 0.0 : g[2];
                double media = (u1 + u2 + u3) / 3.0;
                cs.beginText(); cs.newLineAtOffset(50, y); cs.showText(d.nome()); cs.endText();
                cs.beginText(); cs.newLineAtOffset(300, y); cs.showText(String.format("%.2f", u1)); cs.endText();
                cs.beginText(); cs.newLineAtOffset(360, y); cs.showText(String.format("%.2f", u2)); cs.endText();
                cs.beginText(); cs.newLineAtOffset(420, y); cs.showText(String.format("%.2f", u3)); cs.endText();
                cs.beginText(); cs.newLineAtOffset(480, y); cs.showText(String.format("%.2f", media)); cs.endText();
                y -= 18;
                if (y < 80) break; // simples paginação
            }

            cs.beginText(); cs.newLineAtOffset(50, y-20);
            cs.setFont(PDType1Font.HELVETICA_BOLD, 14);
            cs.showText(lblMediaFinal.getText()); cs.endText();
        }

        // Pergunta ao usuário onde salvar o arquivo
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar Boletim como PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivos PDF", "*.pdf"));
        chooser.setInitialFileName("boletim_" + sel.id() + ".pdf");
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            doc.close();
            return; // usuário cancelou
        }
        // garante extensão .pdf
        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getAbsolutePath() + ".pdf");
        }
        doc.save(file);
        doc.close();
        mostrarAlerta("PDF Gerado", "Boletim salvo como " + file.getAbsolutePath());
    }

    private void mostrarAlerta(String titulo, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    // GradeRow: modelo de linha da tabela
    public static class GradeRow {
        private final int disciplinaId;
        private final StringProperty disciplinaNome = new SimpleStringProperty();
        private final DoubleProperty u1 = new SimpleDoubleProperty(0.0);
        private final DoubleProperty u2 = new SimpleDoubleProperty(0.0);
        private final DoubleProperty u3 = new SimpleDoubleProperty(0.0);
        private final ReadOnlyDoubleWrapper media = new ReadOnlyDoubleWrapper(0.0);

        public GradeRow(int disciplinaId, String nome, double u1, double u2, double u3) {
            this.disciplinaId = disciplinaId;
            this.disciplinaNome.set(nome);
            setU1(u1); setU2(u2); setU3(u3);
            media.bind(new DoublePropertyBinding(this.u1, this.u2, this.u3));
        }

        private void calcularMedia() {
            double m = (getU1() + getU2() + getU3()) / 3.0;
            media.set(Math.round(m * 100.0) / 100.0);
        }

        public int getDisciplinaId() { return disciplinaId; }
        public String getDisciplinaNome() { return disciplinaNome.get(); }
        public StringProperty disciplinaNomeProperty() { return disciplinaNome; }
        public double getU1() { return u1.get(); }
        public DoubleProperty u1Property() { return u1; }
        public void setU1(double v) { u1.set(v); }
        public double getU2() { return u2.get(); }
        public DoubleProperty u2Property() { return u2; }
        public void setU2(double v) { u2.set(v); }
        public double getU3() { return u3.get(); }
        public DoubleProperty u3Property() { return u3; }
        public void setU3(double v) { u3.set(v); }
        public double getMedia() { return media.get(); }
        public ReadOnlyDoubleProperty mediaProperty() { return media.getReadOnlyProperty(); }
    }

    // Binding simples para média (auxiliar)
    private static class DoublePropertyBinding extends javafx.beans.binding.DoubleBinding {
        private final DoubleProperty a, b, c;
        DoublePropertyBinding(DoubleProperty a, DoubleProperty b, DoubleProperty c) { this.a = a; this.b = b; this.c = c; bind(a,b,c); }
        @Override protected double computeValue() { return (a.get()+b.get()+c.get())/3.0; }
    }

    public static void main(String[] args) { launch(args); }
}
