package ecommerce.modelo.produto;

import java.util.Locale;

import ecommerce.excecao.EstoqueInsuficienteException;

/**
 * Classe abstrata base dos produtos da loja.
 * Conceitos: HERANÇA, CLASSE ABSTRATA, ENCAPSULAMENTO, POLIMORFISMO.
 */
public abstract class Produto {

    /** Separador de campos nos arquivos .txt. Não pode aparecer dentro dos textos. */
    protected static final String SEPARADOR = ";";
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private String codigo;
    private String nome;
    private String descricao;
    private String categoria;
    private double preco;
    private int estoque;

    /** Construtor comum; valida os dados via setters. */
    public Produto(String codigo, String nome, String descricao,
                   String categoria, double preco, int estoque) {
        setCodigo(codigo);
        setNome(nome);
        setDescricao(descricao);
        setCategoria(categoria);
        setPreco(preco);
        setEstoque(estoque);
    }

    /** Valida texto obrigatório e sem o separador do arquivo. @return o texto sem espaços nas pontas. */
    protected static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty())
            throw new IllegalArgumentException(campo + " não pode ser vazio.");
        if (valor.contains(SEPARADOR))
            throw new IllegalArgumentException(campo + " não pode conter o caractere '" + SEPARADOR + "'.");
        return valor.trim();
    }

    // ---- Métodos abstratos (cada subclasse define a sua regra) ----

    /** @return true se o estoque é limitado (físico) ou false se ilimitado (digital). */
    public abstract boolean temEstoqueLimitado();

    /** @return true se há disponibilidade para a quantidade solicitada. */
    public abstract boolean estaDisponivel(int quantidade);

    /** @return parte variável do frete para esta quantidade (R$ 2,00/kg no físico; 0 no digital). */
    public abstract double calcularFreteVariavel(int quantidade);

    /** @return true se o produto exige entrega (conta para a taxa fixa de R$ 5,00 do pedido). */
    public abstract boolean exigeEntrega();

    /** @return rótulo do tipo, ex.: "FISICO" ou "DIGITAL" (usado na persistência e na GUI). */
    public abstract String getTipo();

    /** @return atributos específicos do tipo, SEM separador inicial (ex.: "0.250" ou "350.00;http://..."). */
    public abstract String atributosEspecificosParaTexto();

    // ---- Estoque ----

    /** Baixa o estoque. Subclasses com estoque ilimitado sobrescrevem. */
    public void baixarEstoque(int quantidade) throws EstoqueInsuficienteException {
        if (quantidade <= 0)
            throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        if (!estaDisponivel(quantidade))
            throw new EstoqueInsuficienteException(
                    "Estoque insuficiente para '" + nome + "': disponível " + estoque + ", solicitado " + quantidade + ".");
        estoque -= quantidade;
    }

    /** Devolve ao estoque (usado no cancelamento). Subclasses com estoque ilimitado sobrescrevem. */
    public void devolverEstoque(int quantidade) {
        if (quantidade <= 0)
            throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
        estoque += quantidade;
    }

    // ---- Getters / Setters (setters com validação) ----

    public String getCodigo() {
        return codigo;
    }
    /** O código é definido na criação e não pode ser alterado depois. */
    private void setCodigo(String codigo) {
        this.codigo = validarTexto(codigo, "Código");
    }
    public String getNome() {
        return nome;
    }
    public final void setNome(String nome) {
        this.nome = validarTexto(nome, "Nome");
    }
    public String getDescricao() {
        return descricao;
    }
    public final void setDescricao(String descricao) {
        this.descricao = validarTexto(descricao, "Descrição");
    }
    public String getCategoria() {
        return categoria;
    }
    public final void setCategoria(String categoria) {
        this.categoria = validarTexto(categoria, "Categoria");
    }
    public double getPreco() {
        return preco;
    }
    /** @throws IllegalArgumentException se preço negativo ou zero. */
    public final void setPreco(double preco) {
        if (preco <= 0)
            throw new IllegalArgumentException("Preço deve ser maior que zero.");
        this.preco = preco;
    }
    public int getEstoque() {
        return estoque;
    }
    /** @throws IllegalArgumentException se estoque negativo. */
    public final void setEstoque(int estoque) {
        if (estoque < 0)
            throw new IllegalArgumentException("Estoque negativo não permitido.");
        this.estoque = estoque;
    }

    /** Serializa o produto em uma linha do arquivo produtos.txt (usa Locale.US: ponto decimal). */
    public String paraLinhaTexto() {
        return String.format(Locale.US, "%s;%s;%s;%s;%s;%.2f;%d;%s",
                getTipo(), codigo, nome, descricao, categoria, preco, estoque,
                atributosEspecificosParaTexto());
    }

    /** Texto para exibição (listas, mensagens). Não é o formato do arquivo. */
    @Override
    public String toString() {
        return String.format(PT_BR, "%s - %s (%s) - R$ %.2f", codigo, nome, categoria, preco);
    }
}
