package ecommerce.modelo.usuario;

/** Cliente da loja: realiza o próprio cadastro, monta o carrinho e finaliza pedidos. */
public class Cliente extends Usuario {

    private String cpf;
    private String endereco;

    public Cliente(String login, String senha, String nome, String email,
                   String cpf, String endereco) {
        super(login, senha, nome, email);
        setCpf(cpf);
        setEndereco(endereco);
    }

    public String getCpf() {
        return cpf;
    }
    public final void setCpf(String cpf) {
        this.cpf = validarTexto(cpf, "CPF");
    }
    public String getEndereco() {
        return endereco;
    }
    public final void setEndereco(String endereco) {
        this.endereco = validarTexto(endereco, "Endereço");
    }

    @Override public String getPerfil() {
        return "CLIENTE";
    }
    @Override public String atributosEspecificosParaTexto() {
        return cpf + SEPARADOR + endereco;
    }
}
