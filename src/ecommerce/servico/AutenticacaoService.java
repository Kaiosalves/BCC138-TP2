package ecommerce.servico;

import ecommerce.excecao.CredenciaisInvalidasException;
import ecommerce.excecao.PersistenciaException;
import ecommerce.modelo.usuario.Cliente;
import ecommerce.modelo.usuario.Usuario;
import ecommerce.persistencia.RepositorioUsuarios;

/**
 * Serviço responsável pela autenticação de usuários (administradores e clientes)
 * e pelo auto-cadastro de novos clientes no sistema de e-commerce.
 */
public class AutenticacaoService {
    private final RepositorioUsuarios repoUsuarios;

     //Cria o serviço de autenticação injetando o repositório de usuários.

    public AutenticacaoService(RepositorioUsuarios repoUsuarios) {
        if (repoUsuarios == null) {
            throw new IllegalArgumentException("O repositório de usuários não pode ser nulo.");
        }
        this.repoUsuarios = repoUsuarios;
    }

    //Valida as credenciais informadas e retorna o usuário autenticado.
    public Usuario autenticar(String login, String senha) throws CredenciaisInvalidasException {
        // Garante que credenciais vazias ou nulas sejam rejeitadas
        if (login == null || login.trim().isEmpty() || senha == null || senha.trim().isEmpty()) {
            throw new CredenciaisInvalidasException("Informe o login e a senha para entrar.");
        }
        // Normaliza login e senha com trim()
        String loginNormalizado = login.trim();
        String senhaNormalizada = senha.trim();
        Usuario usuario = repoUsuarios.buscarPorLogin(loginNormalizado);
        if (usuario == null || !usuario.verificarSenha(senhaNormalizada)) {
            throw new CredenciaisInvalidasException("Login ou senha inválidos.");
        }
        return usuario;
    }

     //Valida os dados, cria e persiste uma nova conta de Cliente.
    public Cliente cadastrarCliente(String login, String senha, String nome, String email,
                                    String cpf, String endereco)
            throws IllegalArgumentException, PersistenciaException {
        // Valida presença e integridade de todos os campos antes de criar o objeto,
        String loginValido = validarCampoTexto(login, "Login");
        String senhaValida = validarCampoTexto(senha, "Senha");
        String nomeValido = validarCampoTexto(nome, "Nome");
        String emailValido = validarCampoTexto(email, "E-mail");
        String cpfValido = validarCampoTexto(cpf, "CPF");
        String enderecoValido = validarCampoTexto(endereco, "Endereço");

        // Impede sobrescrita silenciosa no Map do repositório
        // e garante que um cliente nunca sobrescreva o usuário administrador pré-cadastrado.
        if (repoUsuarios.existe(loginValido)) {
            throw new IllegalArgumentException(
                    "Já existe um usuário cadastrado com o login \"" + loginValido + "\".");
        }
        // Instancia o Cliente
        Cliente novoCliente = new Cliente(
                loginValido, senhaValida, nomeValido, emailValido, cpfValido, enderecoValido);

        // Adiciona em memória e sincroniza imediatamente no arquivo .txt de usuários.
        repoUsuarios.adicionar(novoCliente);
        repoUsuarios.salvar();

        return novoCliente;
    }

    /**
     * Valida um campo textual obrigatório verificando preenchimento e caracteres
     * incompatíveis com a persistência em arquivo
     */
    private String validarCampoTexto(String valor, String nomeCampo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("O campo " + nomeCampo + " é obrigatório.");
        }
        String resultado = valor.trim();

        // Impede o separador ';' e quebras de linha para proteger a integridade do arquivo .txt.
        if (resultado.indexOf(';') >= 0 || resultado.indexOf('\n') >= 0) {
            throw new IllegalArgumentException(
                    "O campo " + nomeCampo + " não pode conter o caractere ';' nem quebras de linha.");
        }
        return resultado;
    }
}
