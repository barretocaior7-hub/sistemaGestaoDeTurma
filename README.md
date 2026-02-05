# 🎓 Sistema Completo de Gestão de Turma com Login

Sistema desktop com **autenticação** e **controle de acesso** por níveis de permissão.

---

## 🆕 NOVIDADES DA VERSÃO 2.0

✅ **Sistema de Login** completo  
✅ **3 Tipos de Usuários** com permissões diferentes:
- 👨‍🎓 **ALUNO** - Apenas visualiza
- 👨‍🏫 **PROFESSOR** - Cadastra e edita alunos
- 👔 **COORDENADOR** - Acesso total + gerencia usuários

✅ **Tela de Cadastro** de novos usuários  
✅ **Gerenciamento de Usuários** (apenas coordenadores)  
✅ **Sessão de Usuário** (controle de quem está logado)  
✅ **Cores diferentes** por tipo de usuário  
✅ **Backup automático** ao sair

---

## 👤 USUÁRIOS PADRÃO (Já Criados)

| Tipo | Email | Senha |
|------|-------|-------|
| 🔴 Coordenador | admin@escola.com | admin123 |
| 🔵 Professor | professor@escola.com | prof123 |
| 🟢 Aluno | aluno@escola.com | aluno123 |

---

## 📋 PERMISSÕES POR TIPO DE USUÁRIO

### 👨‍🎓 ALUNO
- ✅ Visualizar lista de alunos
- ✅ Ver estatísticas da turma
- ✅ Exportar relatórios
- ❌ Cadastrar alunos
- ❌ Editar dados
- ❌ Excluir registros

### 👨‍🏫 PROFESSOR
- ✅ Visualizar lista de alunos
- ✅ Ver estatísticas
- ✅ **Cadastrar novos alunos**
- ✅ **Editar notas e dados**
- ✅ Exportar relatórios
- ❌ Excluir alunos
- ❌ Gerenciar usuários

### 👔 COORDENADOR (Administrador)
- ✅ **ACESSO TOTAL**
- ✅ Cadastrar alunos
- ✅ Editar dados
- ✅ **Excluir alunos**
- ✅ **Gerenciar usuários do sistema**
- ✅ Ativar/Desativar usuários
- ✅ Excluir usuários
- ✅ Visualizar estatísticas de usuários

---

## 🚀 COMO EXECUTAR

### 1️⃣ Via Terminal
```bash
cd gestao-turma-com-login
mvn clean compile
mvn javafx:run
```

### 2️⃣ Via IDE (IntelliJ/Eclipse)
1. Importe o projeto Maven
2. Execute a classe: `LoginApp.java`

### 3️⃣ Gerar JAR
```bash
mvn clean package
java -jar target/gestao-turma-completo-1.0.0.jar
```

---

## 📁 ESTRUTURA DO PROJETO

```
gestao-turma-com-login/
├── pom.xml
├── src/main/java/br/amparo/gestaoturma/
│   ├── model/
│   │   ├── Aluno.java              # Record do aluno
│   │   ├── Usuario.java            # Record do usuário
│   │   └── TipoUsuario.java        # Enum (ALUNO, PROFESSOR, COORDENADOR)
│   ├── dao/
│   │   ├── AlunoDAO.java           # CRUD de alunos
│   │   └── UsuarioDAO.java         # CRUD de usuários + Login
│   ├── service/
│   │   └── EstatisticaService.java # Cálculos e relatórios
│   ├── util/
│   │   └── SessaoUsuario.java      # Gerencia sessão (Singleton)
│   └── view/
│       ├── LoginApp.java           # ⭐ TELA DE LOGIN (Main)
│       ├── TelaCadastroUsuario.java
│       ├── AppPrincipalComLogin.java # Tela principal com permissões
│       └── TelaGerenciarUsuarios.java # Gerenciar usuários (coordenador)
```

---

## 👨‍💻 TECNOLOGIAS

- **Java 21** (Records, Streams)
- **JavaFX 21** (Interface Gráfica)
- **SQLite** (Banco de Dados)
- **Maven** (Gerenciamento)
- **Padrões**: DAO, Singleton, MVC

---

**Versão**: 2.0  
**Autor**: Professor de Informática
