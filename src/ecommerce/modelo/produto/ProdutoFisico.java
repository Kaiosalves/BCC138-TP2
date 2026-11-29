package ecommerce.modelo.produto;

import java.util.Locale;

/** Produto físico: possui peso e estoque limitado. */
public class ProdutoFisico extends Produto {

    private static final double FRETE_POR_KG = 2.0;

    private double pesoKg;

    public ProdutoFisico(String codigo, String nome, String descricao,
                         String categoria, double preco, int estoque, double pesoKg) {
        super(codigo, nome, descricao, categoria, preco, estoque);
        setPesoKg(pesoKg);
    }

    public double getPesoKg() {
        return pesoKg;
    }
    /** @throws IllegalArgumentException se peso negativo. */
    public final void setPesoKg(double pesoKg) {
        if (pesoKg < 0)
            throw new IllegalArgumentException("Peso não pode ser negativo.");
        this.pesoKg = pesoKg;
    }

    @Override public boolean temEstoqueLimitado() {
        return true;
    }
    @Override public boolean estaDisponivel(int quantidade) {
        return quantidade > 0 && quantidade <= getEstoque();
    }
    /** Só a parte variável (R$ 2,00 por kg). A taxa fixa e o frete grátis são regras do Pedido. */
    @Override public double calcularFreteVariavel(int quantidade) {
        if (quantidade <= 0)
            throw new IllegalArgumentException("Quantidade inválida.");
        return quantidade * pesoKg * FRETE_POR_KG;
    }
    @Override public boolean exigeEntrega() {
        return true;
    }
    @Override public String getTipo() {
        return "FISICO";
    }
    @Override public String atributosEspecificosParaTexto() {
        return String.format(Locale.US, "%.3f", pesoKg);
    }
}
