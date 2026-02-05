package br.amparo.gestaoturma.view;

import br.amparo.gestaoturma.dao.AlunoDAO;
import br.amparo.gestaoturma.dao.TurmaDAO;
import br.amparo.gestaoturma.dao.DisciplinaDAO;
import br.amparo.gestaoturma.model.Disciplina;
import br.amparo.gestaoturma.dao.UsuarioDAO;
import br.amparo.gestaoturma.dao.NotaDAO;
import br.amparo.gestaoturma.model.Aluno;
import br.amparo.gestaoturma.model.Usuario;
import br.amparo.gestaoturma.service.EstatisticaService;
import br.amparo.gestaoturma.util.SessaoUsuario;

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
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.text.Normalizer;
import java.util.Arrays;
import br.amparo.gestaoturma.util.EventBus;
import br.amparo.gestaoturma.dao.AlunoDisciplinaDAO;

/**
 * Tela Principal RESPONSIVA com Sistema de Permissões.
 * Interface se adapta ao redimensionamento da janela.
 * 
 * @author Professor de Informática
 * @version 2.1 - RESPONSIVA
 */
public class AppPrincipalResponsivo extends Application {
    
    // Componentes
    private TextField txtNome;
    private TextField txtIdade;
    private TextField txtNota;
    private TextField txtEmailCadastro;
    private TextField txtCPFCadastro;
    private ComboBox<br.amparo.gestaoturma.model.Turma> cbTurma;
    private ComboBox<String> cbRegistroTipo;
    private DisciplinaDAO disciplinaDAO;
    private NotaDAO notaDAO;
    private AlunoDisciplinaDAO alunoDisciplinaDAO;
    private ListView<Disciplina> listaDisciplinasView;
    private Button btnNovaDisciplina;
    private FlowPane fpDiscRapidas;
    private java.util.Map<Integer, javafx.beans.property.SimpleBooleanProperty> discSelectionMap;
    private java.util.List<CheckBox> chkDiscRapidas;
    private TableView<Aluno> tabelaAlunos;
    private ObservableList<Aluno> alunosObservable;
    
    // Labels de estatísticas
    private Label lblTotal;
    private Label lblMedia;
    private Label lblMaiorNota;
    private Label lblMenorNota;
    private Label lblAprovados;
    private Label lblReprovados;
    
    // Serviços
    private AlunoDAO alunoDAO;
    private UsuarioDAO usuarioDAO;
    private TurmaDAO turmaDAO;
    private EstatisticaService estatisticaService;
    
    // Usuário logado
    private Usuario usuarioLogado;
    // Stage principal para operações de logout/fechamento
    private Stage primaryStage;
    
    // Botões com permissões
    private Button btnSalvar;
    private Button btnEditar;
    private Button btnExcluir;
    private Button btnGerenciarUsuarios;
    private Button btnLimpar;
    private Button btnBoletim;
    
    // Painéis para controle de visibilidade
    private VBox painelEsquerdo;
    private VBox painelDireito;
    
    public static void main(String[] args) {
        launch(args);
    }

    private void atualizarListaDisciplinas() {
        if (listaDisciplinasView == null || disciplinaDAO == null) return;
        java.util.List<Disciplina> todas = disciplinaDAO.listarTodos();
        listaDisciplinasView.getItems().setAll(todas);
        // reconstruir mapa de seleção
        discSelectionMap.clear();
        for (Disciplina d : todas) {
            discSelectionMap.put(d.id(), new javafx.beans.property.SimpleBooleanProperty(false));
        }
        // criar cell factory com CheckBoxListCell exibindo somente o nome da disciplina
        listaDisciplinasView.setCellFactory(lv -> new javafx.scene.control.cell.CheckBoxListCell<Disciplina>(item -> {
            javafx.beans.property.SimpleBooleanProperty p = discSelectionMap.get(item.id());
            if (p == null) {
                p = new javafx.beans.property.SimpleBooleanProperty(false);
                discSelectionMap.put(item.id(), p);
            }
            return p;
        }) {
            @Override
            public void updateItem(Disciplina item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.nome());
                }
            }
        });
    }
    
    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        // Pega usuário logado
        usuarioLogado = SessaoUsuario.getInstancia().getUsuarioLogado();
        
        if (usuarioLogado == null) {
            mostrarAlerta("Erro", "Sessão inválida. Faça login novamente.", Alert.AlertType.ERROR);
            Platform.exit();
            return;
        }
        
        // Inicializa serviços
        alunoDAO = new AlunoDAO();
        turmaDAO = new TurmaDAO();
        usuarioDAO = new UsuarioDAO();
        disciplinaDAO = new DisciplinaDAO();
        notaDAO = new NotaDAO();
        // inicializa mapa de seleção de disciplinas
        discSelectionMap = new java.util.HashMap<>();
        estatisticaService = new EstatisticaService();
        alunosObservable = FXCollections.observableArrayList();
        alunoDisciplinaDAO = new AlunoDisciplinaDAO();
        
        // Configura janela - AGORA É REDIMENSIONÁVEL
        primaryStage.setTitle("Gestão de Turma - " + usuarioLogado.tipoUsuario().getDescricao() + ": " + usuarioLogado.nome());
        primaryStage.setWidth(1200);
        primaryStage.setHeight(750);
        primaryStage.setMinWidth(900);  // Largura mínima
        primaryStage.setMinHeight(600); // Altura mínima
        
        // Layout principal com SplitPane para responsividade
        BorderPane layoutPrincipal = new BorderPane();
        layoutPrincipal.setStyle("-fx-background-color: #f5f5f5;");
        
        // SplitPane horizontal para painéis laterais ajustáveis
        SplitPane splitPaneHorizontal = new SplitPane();
        splitPaneHorizontal.setDividerPositions(0.22, 0.78); // Proporções iniciais
        
        VBox painelCentro = criarPainelTabela();
        painelDireito = criarPainelEstatisticas();

        // Apenas coordenador vê o painel de cadastro à esquerda
        if (usuarioLogado != null && usuarioLogado.isCoordenador()) {
            painelEsquerdo = criarPainelCadastro();
            splitPaneHorizontal.getItems().addAll(painelEsquerdo, painelCentro, painelDireito);
            splitPaneHorizontal.setDividerPositions(0.22, 0.78);
        } else {
            splitPaneHorizontal.getItems().addAll(painelCentro, painelDireito);
            splitPaneHorizontal.setDividerPositions(0.72);
        }

        // após criar painel esquerdo (e a ListView dentro dele), atualiza seleção de disciplinas
        if (painelEsquerdo != null) {
            atualizarListaDisciplinas();
        }

        layoutPrincipal.setTop(criarCabecalho());
        layoutPrincipal.setCenter(splitPaneHorizontal);
        layoutPrincipal.setBottom(criarRodape());
        
        Scene scene = new Scene(layoutPrincipal);
        primaryStage.setScene(scene);
        
        // Adiciona CSS inline para responsividade
        scene.getStylesheets().add("data:text/css," + getCSS());
        
        primaryStage.show();
        
        carregarAlunos();
        aplicarPermissoes();

        // registra listener para atualizações de notas/disciplinas
        EventBus.addListener(event -> {
            if ("notas_atualizadas".equals(event) || "disciplinas_atualizadas".equals(event)) {
                Platform.runLater(() -> {
                    carregarAlunos();
                    if (tabelaAlunos != null) tabelaAlunos.refresh();
                });
            }
        });
        
        // Listener para redimensionamento
        primaryStage.widthProperty().addListener((obs, oldVal, newVal) -> {
            ajustarLayout(newVal.doubleValue());
        });
        
        primaryStage.setOnCloseRequest(event -> {
            event.consume();
            confirmarSaida(primaryStage);
        });
    }
    
    /**
     * Ajusta o layout baseado na largura da janela.
     */
    private void ajustarLayout(double largura) {
        // Se janela muito pequena, oculta painéis laterais
        if (largura < 1000) {
            // Modo compacto
            painelEsquerdo.setMaxWidth(200);
            painelDireito.setMaxWidth(180);
        } else {
            // Modo expandido
            painelEsquerdo.setMaxWidth(Double.MAX_VALUE);
            painelDireito.setMaxWidth(Double.MAX_VALUE);
        }
    }
    
    /**
     * CSS para melhorar responsividade.
     */
    private String getCSS() {
        return """
            .button { -fx-cursor: hand; }
            .button:hover { -fx-opacity: 0.8; }
            .table-view { -fx-font-size: 12px; }
            .text-field { -fx-font-size: 13px; }
            """;
    }
    
    /**
     * Aplica permissões baseadas no tipo de usuário.
     */
    private void aplicarPermissoes() {
        if (usuarioLogado.isAluno()) {
            if (btnSalvar != null) btnSalvar.setDisable(true);
            if (btnEditar != null) btnEditar.setDisable(true);
            if (btnExcluir != null) btnExcluir.setDisable(true);
            if (txtNome != null) txtNome.setDisable(true);
            if (txtIdade != null) txtIdade.setDisable(true);
            if (txtNota != null) txtNota.setDisable(true);
            
        } else if (usuarioLogado.isProfessor()) {
            // Professores NÃO podem cadastrar novos alunos, apenas editar notas e gerenciar turmas
            if (btnSalvar != null) btnSalvar.setDisable(true);
            if (btnEditar != null) btnEditar.setDisable(false);
            if (btnExcluir != null) btnExcluir.setDisable(true);
            // Desabilita todos os campos do formulário de cadastro para evitar criação
            if (txtNome != null) txtNome.setDisable(true);
            if (txtIdade != null) txtIdade.setDisable(true);
            if (txtNota != null) txtNota.setDisable(true);
            if (txtEmailCadastro != null) txtEmailCadastro.setDisable(true);
            if (txtCPFCadastro != null) txtCPFCadastro.setDisable(true);
            if (cbTurma != null) cbTurma.setDisable(true);
            if (btnLimpar != null) btnLimpar.setDisable(true);
            
        } else if (usuarioLogado.isCoordenador()) {
            if (btnSalvar != null) btnSalvar.setDisable(false);
            if (btnEditar != null) btnEditar.setDisable(false);
            if (btnExcluir != null) btnExcluir.setDisable(false);
            if (btnGerenciarUsuarios != null) btnGerenciarUsuarios.setVisible(true);
        }
    }
    
    private VBox criarCabecalho() {
        VBox cabecalho = new VBox(8);
        cabecalho.setAlignment(Pos.CENTER);
        cabecalho.setPadding(new Insets(15));
        
        String corFundo = switch (usuarioLogado.tipoUsuario()) {
            case ALUNO -> "#27ae60";
            case PROFESSOR -> "#3498db";
            case COORDENADOR -> "#e74c3c";
        };
        cabecalho.setStyle("-fx-background-color: " + corFundo + ";");
        
        Label titulo = new Label("🎓 Gestão de Turma - Sala de Aula Digital");
        titulo.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        titulo.setTextFill(Color.WHITE);
        titulo.setWrapText(true); // Quebra texto em telas pequenas
        
        Label subtitulo = new Label("Usuário: " + usuarioLogado.nome() + " (" + usuarioLogado.tipoUsuario().getDescricao() + ")");
        subtitulo.setFont(Font.font("Arial", 13));
        subtitulo.setTextFill(Color.web("#ecf0f1"));
        subtitulo.setWrapText(true);
        
        HBox menuBox = new HBox(10);
        menuBox.setAlignment(Pos.CENTER);
        
        btnGerenciarUsuarios = new Button("👥 Gerenciar Usuários");
        btnGerenciarUsuarios.setStyle("-fx-background-color: white; -fx-text-fill: " + corFundo + "; -fx-font-weight: bold;");
        btnGerenciarUsuarios.setOnAction(e -> abrirGerenciamentoUsuarios());
        btnGerenciarUsuarios.setVisible(false);

        Button btnTurmas = new Button("🏷️ Turmas");
        btnTurmas.setStyle("-fx-background-color: white; -fx-text-fill: " + corFundo + "; -fx-font-weight: bold;");
        btnTurmas.setVisible(false);
        btnTurmas.setOnAction(e -> abrirTurmas());
        
        Button btnLogout = new Button("🚪 Sair");
        btnLogout.setStyle("-fx-background-color: white; -fx-text-fill: " + corFundo + "; -fx-font-weight: bold;");
        btnLogout.setOnAction(e -> fazerLogout());

        Button btnTrocarSenha = new Button("🔒 Trocar Senha");
        btnTrocarSenha.setStyle("-fx-background-color: white; -fx-text-fill: " + corFundo + "; -fx-font-weight: bold;");
        btnTrocarSenha.setOnAction(e -> trocarSenha());
        
        btnBoletim = new Button("📄 Boletim");
        btnBoletim.setStyle("-fx-background-color: white; -fx-text-fill: " + corFundo + "; -fx-font-weight: bold;");
        btnBoletim.setOnAction(e -> {
            try {
                TelaBoletim tela = new TelaBoletim();
                Stage s = new Stage();
                tela.start(s);
                // quando fechar o boletim, recarrega lista de alunos para atualizar médias
                s.setOnHiding(ev -> {
                    carregarAlunos();
                    // refresh table to show updated medias
                    if (tabelaAlunos != null) {
                        tabelaAlunos.refresh();
                    }
                });
            } catch (Exception ex) {
                mostrarAlerta("Erro", "Não foi possível abrir o Boletim: " + ex.getMessage(), Alert.AlertType.ERROR);
            }
        });
        
        // Mostra botão de Turmas apenas para professores e coordenadores
        if (usuarioLogado.isProfessor() || usuarioLogado.isCoordenador()) {
            btnGerenciarUsuarios.setVisible(usuarioLogado.isCoordenador());
            btnTurmas.setVisible(true);
            menuBox.getChildren().addAll(btnGerenciarUsuarios, btnTurmas, btnBoletim, btnTrocarSenha, btnLogout);
        } else {
            menuBox.getChildren().addAll(btnBoletim, btnTrocarSenha, btnLogout);
        }
        
        cabecalho.getChildren().addAll(titulo, subtitulo, menuBox);
        return cabecalho;
    }
    
    private VBox criarPainelCadastro() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(20));
        painel.setMinWidth(200);
        painel.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-width: 0 1 0 0;");
        
        // Título com scroll em telas pequenas
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white;");
        
        VBox conteudo = new VBox(10);
        
        Label lblTitulo = new Label("📝 Cadastro de Aluno");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        Label lblTipoCadastro = new Label("Cadastrar como:");
        cbRegistroTipo = new ComboBox<>();
        cbRegistroTipo.getItems().addAll("Aluno", "Professor");
        cbRegistroTipo.setValue("Aluno");
        cbRegistroTipo.setPrefWidth(200);

        // Lista de disciplinas (visível apenas quando cadastrar PROFESSOR)
        listaDisciplinasView = new ListView<>();
        listaDisciplinasView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        // Exibir somente o nome da disciplina na lista
        listaDisciplinasView.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(br.amparo.gestaoturma.model.Disciplina item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.nome());
            }
        });
        listaDisciplinasView.setPrefHeight(120);
        listaDisciplinasView.getItems().addAll(disciplinaDAO.listarTodos());
        listaDisciplinasView.setVisible(false);

        btnNovaDisciplina = new Button("➕ Nova Disciplina");
        btnNovaDisciplina.setMaxWidth(Double.MAX_VALUE);
        btnNovaDisciplina.setOnAction(e -> {
            TextInputDialog d = new TextInputDialog();
            d.setTitle("Nova Disciplina");
            d.setHeaderText("Criar nova disciplina");
            d.setContentText("Nome:");
            d.showAndWait().ifPresent(nome -> {
                if (nome.trim().isEmpty()) return;
                Disciplina disc = new Disciplina(nome.trim());
                disciplinaDAO.inserir(disc);
                atualizarListaDisciplinas();
            });
        });
        btnNovaDisciplina.setVisible(false);

        // Painel de disciplinas rápidas (Ensino Médio)
        fpDiscRapidas = new FlowPane(8, 8);
        fpDiscRapidas.setPrefWrapLength(200);
        fpDiscRapidas.setVisible(false);
        java.util.List<String> rapidas = Arrays.asList("Matemática", "Física", "Química", "Biologia", "Português", "História", "Geografia", "Inglês");
        chkDiscRapidas = new java.util.ArrayList<>();
        for (String nomeDisc : rapidas) {
            CheckBox cb = new CheckBox(nomeDisc);
            chkDiscRapidas.add(cb);
            fpDiscRapidas.getChildren().add(cb);
        }

        // Campos idade/nota definidos antes do listener para evitar referência fora de escopo
        Label lblIdade = new Label("Idade:");
        txtIdade = new TextField();
        txtIdade.setPromptText("Digite a idade");

        Label lblNota = new Label("Nota (0 a 10):");
        txtNota = new TextField();
        txtNota.setPromptText("Digite a nota");

        // Campos CPF/Email (declarados antes do listener para poder atualizar rótulos dinamicamente)
        Label lblCPF = new Label("CPF (opcional):");
        txtCPFCadastro = new TextField();
        txtCPFCadastro.setPromptText("000.000.000-00 (opcional)");
        txtCPFCadastro.setPrefWidth(200);

        Label lblEmailCadastro = new Label("Email (opcional):");
        txtEmailCadastro = new TextField();
        txtEmailCadastro.setPromptText("seu.email@escola.com (opcional)");
        txtEmailCadastro.setPrefWidth(200);

        cbRegistroTipo.valueProperty().addListener((obs, oldV, newV) -> {
            boolean isProf = "Professor".equals(newV);
            lblTitulo.setText(isProf ? "🧑‍🏫 Cadastro de Professor" : "📝 Cadastro de Aluno");
            // mostra campos específicos (campos e rótulos CPF/Email aparecem diretamente abaixo do Nome)
            lblCPF.setVisible(isProf);
            lblCPF.setManaged(isProf);
            txtCPFCadastro.setVisible(isProf);
            txtCPFCadastro.setManaged(isProf);
            lblEmailCadastro.setVisible(isProf);
            lblEmailCadastro.setManaged(isProf);
            txtEmailCadastro.setVisible(isProf);
            txtEmailCadastro.setManaged(isProf);
            // Atualiza textos conforme tipo selecionado
            lblCPF.setText(isProf ? "CPF do Professor:" : "CPF do Aluno (opcional):");
            lblEmailCadastro.setText(isProf ? "Email do Professor:" : "Email do Aluno (opcional):");
            txtCPFCadastro.setPromptText(isProf ? "000.000.000-00" : "000.000.000-00 (opcional)");
            txtEmailCadastro.setPromptText(isProf ? "professor@escola.com" : "seu.email@escola.com (opcional)");
            listaDisciplinasView.setVisible(isProf);
            listaDisciplinasView.setManaged(isProf);
            btnNovaDisciplina.setVisible(isProf);
            btnNovaDisciplina.setManaged(isProf);
            fpDiscRapidas.setVisible(isProf);
            fpDiscRapidas.setManaged(isProf);
            // idade/nota só para alunos
            boolean mostrarIdade = !isProf;
            lblIdade.setVisible(mostrarIdade);
            lblIdade.setManaged(mostrarIdade);
            txtIdade.setVisible(mostrarIdade);
            txtIdade.setManaged(mostrarIdade);
            lblNota.setVisible(mostrarIdade);
            lblNota.setManaged(mostrarIdade);
            txtNota.setVisible(mostrarIdade);
            txtNota.setManaged(mostrarIdade);
            // idade/nota serão agrupados em HBoxes (visibilidade ajustada no momento da criação)
        });

        // Somente coordenador pode escolher tipo de cadastro/professor
        boolean isCoordenador = usuarioLogado != null && usuarioLogado.isCoordenador();
        cbRegistroTipo.setVisible(isCoordenador);
        lblTipoCadastro.setVisible(isCoordenador);
        btnNovaDisciplina.setVisible(listaDisciplinasView.isVisible());
        
        Label lblNome = new Label("Nome Completo:");
        txtNome = new TextField();
        txtNome.setPromptText("Digite o nome");
        txtNome.setPrefWidth(200);
        
        // (declarações movidas acima para permitir atualização dinâmica)

        
        
        Label lblTurma = new Label("Turma:");
        cbTurma = new ComboBox<>();
        cbTurma.getItems().addAll(turmaDAO.listarTodos());
        cbTurma.setPromptText("Selecione a turma (opcional)");
        cbTurma.setPrefWidth(200);
        
        btnSalvar = new Button("💾 Salvar");
        btnSalvar.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold;");
        btnSalvar.setMaxWidth(Double.MAX_VALUE);
        btnSalvar.setOnAction(e -> salvarAluno());
        
        btnLimpar = new Button("🔄 Limpar");
        btnLimpar.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white;");
        btnLimpar.setMaxWidth(Double.MAX_VALUE);
        btnLimpar.setOnAction(e -> limparCampos());
        
        VBox infoPermissoes = new VBox(5);
        infoPermissoes.setPadding(new Insets(10));
        infoPermissoes.setStyle("-fx-background-color: #ecf0f1; -fx-background-radius: 5;");
        
        Label lblPermissoes = new Label("📌 Suas Permissões:");
        lblPermissoes.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        
        String permissoes = switch (usuarioLogado.tipoUsuario()) {
            case ALUNO -> "✓ Visualizar\n✓ Estatísticas\n✗ Editar";
            case PROFESSOR -> "✓ Cadastrar\n✓ Editar notas\n✗ Excluir";
            case COORDENADOR -> "✓ Acesso Total\n✓ Gerenciar\n✓ Tudo";
        };
        
        Label lblTextoPermissoes = new Label(permissoes);
        lblTextoPermissoes.setFont(Font.font("Arial", 10));
        lblTextoPermissoes.setWrapText(true);
        
        infoPermissoes.getChildren().addAll(lblPermissoes, lblTextoPermissoes);
        
        // Monta formulário básico (campos comuns)
        conteudo.getChildren().addAll(lblTitulo, new Separator(), lblTipoCadastro, cbRegistroTipo, lblNome, txtNome);

        // Campos específicos para professor/coord (CPF, Email)
        conteudo.getChildren().addAll(lblCPF, txtCPFCadastro, lblEmailCadastro, txtEmailCadastro);

        // Campos comuns a aluno
        conteudo.getChildren().addAll(lblIdade, txtIdade, lblNota, txtNota, lblTurma, cbTurma);

        // Área de disciplinas (aparece quando selecionar Professor)
        Label lblDisciplinas = new Label("Disciplinas");
        conteudo.getChildren().addAll(lblDisciplinas, listaDisciplinasView, btnNovaDisciplina);

        // Botões
        conteudo.getChildren().addAll(btnSalvar, btnLimpar, new Separator(), infoPermissoes);

        // Ajusta visibilidade inicial conforme permissões e tipo padrão
        boolean mostrarCamposProfessor = "Professor".equals(cbRegistroTipo.getValue());
        lblCPF.setVisible(mostrarCamposProfessor);
        lblCPF.setManaged(mostrarCamposProfessor);
        txtCPFCadastro.setVisible(mostrarCamposProfessor);
        txtCPFCadastro.setManaged(mostrarCamposProfessor);
        lblEmailCadastro.setVisible(mostrarCamposProfessor);
        lblEmailCadastro.setManaged(mostrarCamposProfessor);
        txtEmailCadastro.setVisible(mostrarCamposProfessor);
        txtEmailCadastro.setManaged(mostrarCamposProfessor);
        // idade/nota visibilidade inicial
        boolean mostrarIdadeInicial = !mostrarCamposProfessor;
        lblIdade.setVisible(mostrarIdadeInicial);
        lblIdade.setManaged(mostrarIdadeInicial);
        txtIdade.setVisible(mostrarIdadeInicial);
        txtIdade.setManaged(mostrarIdadeInicial);
        lblNota.setVisible(mostrarIdadeInicial);
        lblNota.setManaged(mostrarIdadeInicial);
        txtNota.setVisible(mostrarIdadeInicial);
        txtNota.setManaged(mostrarIdadeInicial);
        listaDisciplinasView.setVisible("Professor".equals(cbRegistroTipo.getValue()));
        listaDisciplinasView.setManaged("Professor".equals(cbRegistroTipo.getValue()));
        lblDisciplinas.setVisible("Professor".equals(cbRegistroTipo.getValue()));
        lblDisciplinas.setManaged("Professor".equals(cbRegistroTipo.getValue()));
        
        scrollPane.setContent(conteudo);
        painel.getChildren().add(scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        
        return painel;
    }
    
    private VBox criarPainelTabela() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(20));
        painel.setStyle("-fx-background-color: white;");
        
        Label lblTitulo = new Label("📊 Lista de Alunos Cadastrados");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        
        // Tabela RESPONSIVA
        tabelaAlunos = new TableView<>();
        tabelaAlunos.setItems(alunosObservable);
        tabelaAlunos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        TableColumn<Aluno, Integer> colunaId = new TableColumn<>("ID");
        colunaId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().id())
        );
        colunaId.setMinWidth(40);
        colunaId.setPrefWidth(50);

        TableColumn<Aluno, String> colunaNome = new TableColumn<>("Nome");
        colunaNome.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleStringProperty(cellData.getValue().nome())
        );
        colunaNome.setMinWidth(150);
        colunaNome.setPrefWidth(250);

        TableColumn<Aluno, Integer> colunaIdade = new TableColumn<>("Idade");
        colunaIdade.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().idade())
        );
        colunaIdade.setMinWidth(50);
        colunaIdade.setPrefWidth(70);

        TableColumn<Aluno, Double> colunaNota = new TableColumn<>("Nota");
        colunaNota.setCellValueFactory(cellData -> {
            Aluno a = cellData.getValue();
            double media = calcularMediaBoletim(a.id());
            return new javafx.beans.property.SimpleObjectProperty<>(media);
        });
        colunaNota.setMinWidth(50);
        colunaNota.setPrefWidth(70);
        
        TableColumn<Aluno, String> colunaStatus = new TableColumn<>("Status");
        colunaStatus.setCellValueFactory(cellData -> {
            Aluno a = cellData.getValue();
            double media = calcularMediaBoletim(a.id());
            String status = media >= 6.0 ? "Aprovado" : "Reprovado";
            return new javafx.beans.property.SimpleStringProperty(status);
        });
        colunaStatus.setMinWidth(80);
        colunaStatus.setPrefWidth(100);
        
        tabelaAlunos.getColumns().addAll(colunaId, colunaNome, colunaIdade, colunaNota, colunaStatus);
        
        // Botões que se adaptam
        FlowPane botoesAcao = new FlowPane(10, 10);
        botoesAcao.setAlignment(Pos.CENTER);
        
        Button btnAtualizar = new Button("🔄 Atualizar");
        btnAtualizar.setOnAction(e -> carregarAlunos());
        
        btnEditar = new Button("✏️ Editar");
        btnEditar.setOnAction(e -> editarAluno());
        
        btnExcluir = new Button("🗑️ Excluir");
        btnExcluir.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        btnExcluir.setOnAction(e -> excluirAluno());
        
        botoesAcao.getChildren().addAll(btnAtualizar, btnEditar, btnExcluir);
        
        painel.getChildren().addAll(lblTitulo, tabelaAlunos, botoesAcao);
        VBox.setVgrow(tabelaAlunos, Priority.ALWAYS);
        
        return painel;
    }
    
    private VBox criarPainelEstatisticas() {
        VBox painel = new VBox(10);
        painel.setPadding(new Insets(20));
        painel.setMinWidth(180);
        painel.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-width: 0 0 0 1;");
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white;");
        
        VBox conteudo = new VBox(10);
        
        Label lblTitulo = new Label("📈 Estatísticas");
        lblTitulo.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        
        VBox containerTotal = criarLabelEstatistica("Total:", "0");
        VBox containerMedia = criarLabelEstatistica("Média:", "0.00");
        VBox containerMaior = criarLabelEstatistica("Maior:", "0.00");
        VBox containerMenor = criarLabelEstatistica("Menor:", "0.00");
        VBox containerAprovados = criarLabelEstatistica("Aprovados:", "0");
        VBox containerReprovados = criarLabelEstatistica("Reprovados:", "0");
        
        Label lblExportar = new Label("📤 Exportar");
        lblExportar.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        
        Button btnExportarTXT = new Button("📄 TXT");
        btnExportarTXT.setMaxWidth(Double.MAX_VALUE);
        btnExportarTXT.setOnAction(e -> exportarTXT());
        
        Button btnExportarCSV = new Button("📊 CSV");
        btnExportarCSV.setMaxWidth(Double.MAX_VALUE);
        btnExportarCSV.setOnAction(e -> exportarCSV());
        
        conteudo.getChildren().addAll(
            lblTitulo, new Separator(),
            containerTotal, containerMedia,
            containerMaior, containerMenor,
            containerAprovados, containerReprovados,
            new Separator(),
            lblExportar,
            btnExportarTXT, btnExportarCSV
        );
        
        scrollPane.setContent(conteudo);
        painel.getChildren().add(scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        
        return painel;
    }
    
    private VBox criarLabelEstatistica(String titulo, String valorInicial) {
        VBox container = new VBox(2);
        
        Label lblTitulo = new Label(titulo);
        lblTitulo.setFont(Font.font("Arial", FontWeight.NORMAL, 11));
        lblTitulo.setTextFill(Color.web("#7f8c8d"));
        
        Label lblValor = new Label(valorInicial);
        lblValor.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        lblValor.setTextFill(Color.web("#2c3e50"));
        
        container.getChildren().addAll(lblTitulo, lblValor);
        
        if (titulo.contains("Total")) lblTotal = lblValor;
        else if (titulo.contains("Média")) lblMedia = lblValor;
        else if (titulo.contains("Maior")) lblMaiorNota = lblValor;
        else if (titulo.contains("Menor")) lblMenorNota = lblValor;
        else if (titulo.contains("Aprovados")) lblAprovados = lblValor;
        else if (titulo.contains("Reprovados")) lblReprovados = lblValor;
        
        return container;
    }
    
    private HBox criarRodape() {
        HBox rodape = new HBox();
        rodape.setAlignment(Pos.CENTER);
        rodape.setPadding(new Insets(10));
        rodape.setStyle("-fx-background-color: #34495e;");
        
        Label lblRodape = new Label("Sistema Responsivo | Java 21 + JavaFX 21 + SQLite");
        lblRodape.setTextFill(Color.WHITE);
        lblRodape.setFont(Font.font("Arial", 11));
        lblRodape.setWrapText(true);
        
        rodape.getChildren().add(lblRodape);
        return rodape;
    }
    
    private void salvarAluno() {
        try {
            // Se coordenador escolheu cadastrar PROFESSOR
            if (cbRegistroTipo != null && "Professor".equals(cbRegistroTipo.getValue())) {
                String nome = txtNome.getText().trim();
                String cpf = txtCPFCadastro.getText().trim();
                String email = txtEmailCadastro.getText().trim();
                String senhaPadrao = "123456";

                if (nome.isEmpty() || cpf.isEmpty() || email.isEmpty()) {
                    mostrarAlerta("Campos obrigatórios", "Preencha nome, CPF e email para o professor.", Alert.AlertType.WARNING);
                    return;
                }

                if (usuarioDAO.emailExiste(email)) {
                    mostrarAlerta("Aviso", "Email já cadastrado.", Alert.AlertType.WARNING);
                    return;
                }

                if (usuarioDAO.cpfExiste(cpf)) {
                    mostrarAlerta("Aviso", "CPF já cadastrado.", Alert.AlertType.WARNING);
                    return;
                }

                br.amparo.gestaoturma.model.Usuario novo = new br.amparo.gestaoturma.model.Usuario(nome, cpf, email, senhaPadrao, br.amparo.gestaoturma.model.TipoUsuario.PROFESSOR);
                int userId = usuarioDAO.inserirRetornandoId(novo);
                // fallback: se inserção não retornou id, mas email existe, busca id por email
                if (userId <= 0 && usuarioDAO.emailExiste(email)) {
                    userId = usuarioDAO.buscarIdPorEmail(email);
                }
                System.out.println("[DEBUG] userId retornado: " + userId + " para email=" + email);
                if (userId > 0) {
                    // associa disciplinas selecionadas
                        if (discSelectionMap != null) {
                            for (java.util.Map.Entry<Integer, javafx.beans.property.SimpleBooleanProperty> e : discSelectionMap.entrySet()) {
                                try {
                                    boolean sel = e.getValue().get();
                                    System.out.println("[DEBUG] disciplinaId=" + e.getKey() + " selecionada=" + sel);
                                    if (sel) {
                                        boolean ok = disciplinaDAO.associarProfessorDisciplina(userId, e.getKey());
                                        System.out.println("[DEBUG] associarProfessorDisciplina(prof=" + userId + ", disc=" + e.getKey() + ") => " + ok);
                                    }
                                } catch (Exception ex) {
                                    System.err.println("[ERROR] ao processar associacao discId=" + e.getKey() + ": " + ex.getMessage());
                                }
                            }
                        }
                    // associa disciplinas rápidas selecionadas (cria disciplina se necessário)
                    if (chkDiscRapidas != null) {
                        java.util.List<Disciplina> todas = disciplinaDAO.listarTodos();
                        boolean houveCriacao = false;
                        for (CheckBox c : chkDiscRapidas) {
                            if (!c.isSelected()) continue;
                            String nomeDisc = c.getText();
                            Disciplina encontrada = todas.stream().filter(dd -> dd.nome().equalsIgnoreCase(nomeDisc)).findFirst().orElse(null);
                            int discId = -1;
                            if (encontrada == null) {
                                Disciplina nova = new Disciplina(nomeDisc);
                                discId = disciplinaDAO.inserirRetornandoId(nova);
                                if (discId > 0) {
                                    houveCriacao = true;
                                    // atualizar lista local para evitar duplicatas na mesma execução
                                    todas = disciplinaDAO.listarTodos();
                                }
                            } else {
                                discId = encontrada.id();
                            }
                            if (discId > 0) {
                                boolean ok2 = disciplinaDAO.associarProfessorDisciplina(userId, discId);
                                System.out.println("[DEBUG] associarProfessorDisciplina(prof=" + userId + ", disc=" + discId + ") => " + ok2);
                            }
                        }
                        // se criamos disciplinas via rápidas, atualiza a ListView para mostrar todas
                        if (houveCriacao && listaDisciplinasView != null) {
                            listaDisciplinasView.getItems().setAll(disciplinaDAO.listarTodos());
                        }
                    }
                    mostrarAlerta("Sucesso", "Professor cadastrado com sucesso!", Alert.AlertType.INFORMATION);
                    limparCampos();
                    carregarAlunos();
                    return;
                } else {
                    mostrarAlerta("Erro", "Não foi possível cadastrar professor.", Alert.AlertType.ERROR);
                    return;
                }
            }

            String nome = txtNome.getText().trim();
            if (nome.isEmpty()) {
                mostrarAlerta("Campo Obrigatório", "Informe o nome.", Alert.AlertType.WARNING);
                return;
            }
            
            int idade = Integer.parseInt(txtIdade.getText().trim());
            double nota = Double.parseDouble(txtNota.getText().trim().replace(",", "."));
            
            Aluno aluno = new Aluno(nome, idade, nota);
            int alunoId = alunoDAO.inserirRetornandoId(aluno);
            if (alunoId > 0) {
                // Se o usuário logado for professor ou coordenador e informou email, cria usuário com senha padrão
                if (usuarioLogado != null && (usuarioLogado.isProfessor() || usuarioLogado.isCoordenador())) {
                    String email = txtEmailCadastro == null ? "" : txtEmailCadastro.getText().trim();
                    String cpf = txtCPFCadastro == null ? "" : txtCPFCadastro.getText().trim();
                    if (!email.isEmpty()) {
                        if (usuarioDAO.emailExiste(email)) {
                            mostrarAlerta("Aviso", "Email já cadastrado. Conta não criada.", Alert.AlertType.WARNING);
                        } else {
                            if (cpf.isEmpty()) {
                                cpf = "GEN-" + System.currentTimeMillis();
                            }
                            // Garante CPF único
                            while (usuarioDAO.cpfExiste(cpf)) {
                                cpf = cpf + "-" + (int) (Math.random() * 1000);
                            }
                            try {
                                br.amparo.gestaoturma.model.Usuario novo = new br.amparo.gestaoturma.model.Usuario(nome, cpf, email, "123456", br.amparo.gestaoturma.model.TipoUsuario.ALUNO);
                                usuarioDAO.inserir(novo);
                                mostrarAlerta("Conta criada", "Usuário criado com login: " + email + "\nSenha padrão: 123456", Alert.AlertType.INFORMATION);
                            } catch (Exception ex) {
                                mostrarAlerta("Erro", "Não foi possível criar conta do usuário: " + ex.getMessage(), Alert.AlertType.ERROR);
                            }
                    }
                }
                    // Se turma selecionada, associa aluno à turma
                    if (cbTurma != null) {
                        br.amparo.gestaoturma.model.Turma sel = cbTurma.getValue();
                        if (sel != null) {
                            turmaDAO.inserirAlunoTurma(sel.id(), alunoId);
                        }
                    }
                }

                mostrarAlerta("Sucesso!", "Aluno cadastrado!", Alert.AlertType.INFORMATION);
                limparCampos();
                carregarAlunos();
            } else {
                mostrarAlerta("Erro", "Não foi possível cadastrar aluno.", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            mostrarAlerta("Erro", "Dados inválidos.", Alert.AlertType.WARNING);
        }
    }
    
    private void carregarAlunos() {
        List<Aluno> todos = alunoDAO.listarTodos();
        alunosObservable.clear();

        // recalcula a nota exibida para cada aluno com base nas disciplinas selecionadas
        java.util.List<Aluno> listaAtualizada = new java.util.ArrayList<>();
        for (Aluno a : todos) {
            double media = calcularMediaBoletim(a.id());
            Aluno atualizado = new Aluno(a.id(), a.nome(), a.idade(), media);
            listaAtualizada.add(atualizado);
        }

        if (usuarioLogado != null && usuarioLogado.isAluno()) {
            Aluno encontrado = listaAtualizada.stream()
                    .filter(a -> nomesCoincidem(a.nome(), usuarioLogado.nome()))
                    .findFirst().orElse(null);
            if (encontrado != null) {
                alunosObservable.add(encontrado);
                atualizarEstatisticas(List.of(encontrado));
            } else {
                atualizarEstatisticas(List.of());
            }
        } else {
            alunosObservable.addAll(listaAtualizada);
            atualizarEstatisticas(listaAtualizada);
        }
    }

    // Calcula a média do boletim para um aluno usando notas salvas
    private double calcularMediaBoletim(int alunoId) {
        try {
            Map<Integer, Double[]> mapa = notaDAO.carregarNotasParaAluno(alunoId);
            java.util.List<Disciplina> todas = disciplinaDAO.listarTodos();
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
            System.err.println("✗ Erro ao calcular média do boletim (dashboard): " + e.getMessage());
            return 0.0;
        }
    }

    // Normaliza e compara nomes (remove acentos, case-insensitive, trim)
    private boolean nomesCoincidem(String nomeAluno, String nomeUsuario) {
        if (nomeAluno == null || nomeUsuario == null) return false;
        String a = normalize(nomeAluno);
        String b = normalize(nomeUsuario);
        if (a.equals(b)) return true;
        return a.contains(b) || b.contains(a);
    }

    private String normalize(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        n = n.replaceAll("\\p{M}", "");
        return n.toLowerCase().trim();
    }
    
    private void atualizarEstatisticas(List<Aluno> alunos) {
        lblTotal.setText(String.valueOf(estatisticaService.contarTotal(alunos)));
        lblMedia.setText(String.format("%.2f", estatisticaService.calcularMedia(alunos)));
        lblMaiorNota.setText(String.format("%.2f", estatisticaService.encontrarMaiorNota(alunos)));
        lblMenorNota.setText(String.format("%.2f", estatisticaService.encontrarMenorNota(alunos)));
        lblAprovados.setText(String.valueOf(estatisticaService.contarAprovados(alunos)));
        lblReprovados.setText(String.valueOf(estatisticaService.contarReprovados(alunos)));
    }
    
    private void limparCampos() {
        txtNome.clear();
        txtIdade.clear();
        txtNota.clear();
        if (txtEmailCadastro != null) txtEmailCadastro.clear();
        if (txtCPFCadastro != null) txtCPFCadastro.clear();
    }
    
    private void editarAluno() {
        Aluno selecionado = tabelaAlunos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta("Selecione", "Selecione um aluno.", Alert.AlertType.WARNING);
            return;
        }
        // Diálogo de edição: somente Nome e Idade (não permite alterar nota aqui)
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Editar Aluno");
        dialog.setHeaderText("Editar " + selecionado.nome());

        ButtonType salvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nomeField = new TextField(selecionado.nome());
        TextField idadeField = new TextField(String.valueOf(selecionado.idade()));

        grid.add(new Label("Nome:"), 0, 0);
        grid.add(nomeField, 1, 0);
        grid.add(new Label("Idade:"), 0, 1);
        grid.add(idadeField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        // Validação simples: desabilita botão salvar enquanto nome vazio
        Node botaoSalvar = dialog.getDialogPane().lookupButton(salvar);
        botaoSalvar.setDisable(nomeField.getText().trim().isEmpty());
        nomeField.textProperty().addListener((obs, oldV, newV) -> botaoSalvar.setDisable(newV.trim().isEmpty()));

        Optional<ButtonType> resultado = dialog.showAndWait();
        if (resultado.isPresent() && resultado.get() == salvar) {
            try {
                String nome = nomeField.getText().trim();
                int idade = Integer.parseInt(idadeField.getText().trim());
                // preserva a nota atual do aluno
                double notaAtual = selecionado.nota();

                Aluno atualizado = new Aluno(selecionado.id(), nome, idade, notaAtual);
                if (alunoDAO.atualizar(atualizado)) {
                    mostrarAlerta("Sucesso!", "Atualizado!", Alert.AlertType.INFORMATION);
                    limparCampos();
                    carregarAlunos();
                } else {
                    mostrarAlerta("Erro", "Não foi possível atualizar.", Alert.AlertType.ERROR);
                }
            } catch (Exception e) {
                mostrarAlerta("Erro", "Dados inválidos.", Alert.AlertType.ERROR);
            }
        }
    }
    
    private void excluirAluno() {
        Aluno selecionado = tabelaAlunos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta("Selecione", "Selecione um aluno.", Alert.AlertType.WARNING);
            return;
        }
        
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Excluir");
        confirmacao.setHeaderText("Excluir " + selecionado.nome() + "?");
        
        if (confirmacao.showAndWait().get() == ButtonType.OK) {
            if (alunoDAO.deletar(selecionado.id())) {
                mostrarAlerta("Sucesso!", "Excluído!", Alert.AlertType.INFORMATION);
                carregarAlunos();
            }
        }
    }
    
    private void exportarTXT() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salvar TXT");
        fileChooser.setInitialFileName("relatorio.txt");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("TXT", "*.txt"));
        
        File arquivo = fileChooser.showSaveDialog(tabelaAlunos.getScene().getWindow());
        if (arquivo != null) {
            try (FileWriter writer = new FileWriter(arquivo)) {
                writer.write(estatisticaService.exportarParaTXT(alunoDAO.listarTodos()));
                mostrarAlerta("Sucesso!", "TXT exportado!", Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                mostrarAlerta("Erro", "Erro ao exportar.", Alert.AlertType.ERROR);
            }
        }
    }
    
    private void exportarCSV() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salvar CSV");
        fileChooser.setInitialFileName("alunos.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        
        File arquivo = fileChooser.showSaveDialog(tabelaAlunos.getScene().getWindow());
        if (arquivo != null) {
            try (FileWriter writer = new FileWriter(arquivo)) {
                writer.write(estatisticaService.exportarParaCSV(alunoDAO.listarTodos()));
                mostrarAlerta("Sucesso!", "CSV exportado!", Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                mostrarAlerta("Erro", "Erro ao exportar.", Alert.AlertType.ERROR);
            }
        }
    }
    
    private void abrirGerenciamentoUsuarios() {
        try {
            TelaGerenciarUsuarios tela = new TelaGerenciarUsuarios();
            Stage stage = new Stage();
            tela.start(stage);
        } catch (Exception e) {
            mostrarAlerta("Erro", "Erro: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void abrirTurmas() {
        try {
            TelaTurma tela = new TelaTurma();
            Stage stage = new Stage();
            tela.start(stage);
        } catch (Exception e) {
            mostrarAlerta("Erro", "Erro ao abrir Turmas: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    private void fazerLogout() {
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Logout");
        confirmacao.setHeaderText("Deseja sair?");
        
        if (confirmacao.showAndWait().get() == ButtonType.OK) {
            SessaoUsuario.getInstancia().logout();
            
            try {
                LoginApp loginApp = new LoginApp();
                Stage novoStage = new Stage();
                loginApp.start(novoStage);
                if (this.primaryStage != null) this.primaryStage.close();
            } catch (Exception e) {
                    mostrarAlerta("Erro", "Erro ao abrir login: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }

    }

    private void confirmarSaida(Stage stage) {
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Sair");
        confirmacao.setHeaderText("Sair do sistema?");
        confirmacao.setContentText("Backup será realizado.");
        
        if (confirmacao.showAndWait().get() == ButtonType.OK) {
            alunoDAO.realizarBackup();
            Platform.exit();
        }
    }
    
    private void mostrarAlerta(String titulo, String mensagem, Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    private void trocarSenha() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Trocar Senha");
        dialog.setHeaderText("Altere sua senha");

        ButtonType btnSalvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        PasswordField txtAtual = new PasswordField();
        txtAtual.setPromptText("Senha atual");
        PasswordField txtNova = new PasswordField();
        txtNova.setPromptText("Nova senha (mínimo 4 caracteres)");
        PasswordField txtConf = new PasswordField();
        txtConf.setPromptText("Confirmar nova senha");

        grid.add(new Label("Senha atual:"), 0, 0);
        grid.add(txtAtual, 1, 0);
        grid.add(new Label("Nova senha:"), 0, 1);
        grid.add(txtNova, 1, 1);
        grid.add(new Label("Confirmar nova:"), 0, 2);
        grid.add(txtConf, 1, 2);

        dialog.getDialogPane().setContent(grid);

        // Valida botão salvar
        Node botaoSalvar = dialog.getDialogPane().lookupButton(btnSalvar);
        botaoSalvar.setDisable(true);
        txtAtual.textProperty().addListener((o, oldV, newV) -> {
            botaoSalvar.setDisable(newV.trim().isEmpty() || txtNova.getText().trim().length() < 4 || !txtNova.getText().equals(txtConf.getText()));
        });
        txtNova.textProperty().addListener((o, oldV, newV) -> {
            botaoSalvar.setDisable(txtAtual.getText().trim().isEmpty() || newV.trim().length() < 4 || !newV.equals(txtConf.getText()));
        });
        txtConf.textProperty().addListener((o, oldV, newV) -> {
            botaoSalvar.setDisable(txtAtual.getText().trim().isEmpty() || txtNova.getText().trim().length() < 4 || !txtNova.getText().equals(newV));
        });

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == btnSalvar) {
            String atual = txtAtual.getText();
            String nova = txtNova.getText();
            if (usuarioLogado == null) {
                mostrarAlerta("Erro", "Sessão inválida.", Alert.AlertType.ERROR);
                return;
            }

            // Verifica senha atual via autenticar
            Usuario verificado = usuarioDAO.autenticar(usuarioLogado.email(), atual);
            if (verificado == null) {
                mostrarAlerta("Erro", "Senha atual incorreta.", Alert.AlertType.ERROR);
                return;
            }

            try {
                Usuario atualizado = new Usuario(usuarioLogado.id(), usuarioLogado.nome(), usuarioLogado.cpf(), usuarioLogado.email(), nova, usuarioLogado.tipoUsuario(), usuarioLogado.ativo());
                if (usuarioDAO.atualizar(atualizado)) {
                    SessaoUsuario.getInstancia().setUsuarioLogado(atualizado);
                    usuarioLogado = atualizado;
                    mostrarAlerta("Sucesso", "Senha atualizada com sucesso.", Alert.AlertType.INFORMATION);
                } else {
                    mostrarAlerta("Erro", "Falha ao atualizar senha.", Alert.AlertType.ERROR);
                }
            } catch (Exception e) {
                mostrarAlerta("Erro", e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }
}
