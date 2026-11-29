package ecommerce.modelo.usuario;

/** Classe abstrata base dos perfis de usuário. */
public abstract class Usuario {

    /** Separador de campos nos arquivos .txt. Não pode aparecer dentro dos textos. */
    protected static final String SEPARADOR = ";";

    private String login;
    private String senha;
    private String nome;
    private String email;

    public Usuario(String login, String senha, String nome, String email) {
        setLogin(login);
        setSenha(senha);
        setNome(nome);
        setEmail(email);
    }

    /** Valida texto obrigatório e sem o separador do arquivo. @return o texto sem espaços nas pontas. */
    protected static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty())
            throw new IllegalArgumentException(campo + " não pode ser vazio.");
        if (valor.contains(SEPARADOR))
            throw new IllegalArgumentException(campo + " não pode conter o caractere '" + SEPARADOR + "'.");
        return valor.trim();
    }

    /** @return "ADMIN" ou "CLIENTE" (usado na persistência e para decidir a tela a abrir). */
    public abstract String getPerfil();

    /** @return atributos específicos do perfil, SEM separador inicial (vazio se não houver). */
    public abstract String atributosEspecificosParaTexto();

    /** @return true se a senha informada confere. */
    public boolean verificarSenha(String senhaInformada) {
        return senha.equals(senhaInformada);
    }

    public String getLogin() {
        return login;
    }
    public final void setLogin(String login) {
        this.login = validarTexto(login, "Login");
    }
    public String getSenha() {
        return senha;
    }
    public final void setSenha(String senha) {
        this.senha = validarTexto(senha, "Senha");
    }
    public String getNome() {
        return nome;
    }
    public final void setNome(String nome) {
        this.nome = validarTexto(nome, "Nome");
    }
    public String getEmail() {
        return email;
    }
    public final void setEmail(String email) {
        this.email = validarTexto(email, "Email");
    }

    /**
     * Linha do usuarios.txt: perfil;login;senha;nome;email;atributos-específicos.
     * Para administrador o último campo fica vazio (ao ler, use split(";", -1)).
     */
    public String paraLinhaTexto() {
        return String.join(SEPARADOR, getPerfil(), login, senha, nome, email,
                atributosEspecificosParaTexto());
    }

    /** Texto para exibição. Não expõe a senha. */
    @Override
    public String toString() {
        return nome + " (" + login + ")";
    }
}
