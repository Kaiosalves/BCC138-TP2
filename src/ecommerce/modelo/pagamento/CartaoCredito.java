package ecommerce.modelo.pagamento;

/** Cartão: até 6x; sem juros até 3x; a partir da 4ª parcela, juros de 2% ao mês. */
public class CartaoCredito extends FormaPagamento {

    private static final int PARCELAS_MAXIMAS = 6;
    private static final int PARCELAS_SEM_JUROS = 3;
    private static final double JUROS_MENSAL = 0.02;

    private int parcelas;

    /** @throws IllegalArgumentException se parcelas fora do intervalo 1..6. */
    public CartaoCredito(int parcelas) {
        setParcelas(parcelas);
    }

    public int getParcelas() {
        return parcelas;
    }

    public final void setParcelas(int parcelas) {
        if (parcelas < 1 || parcelas > PARCELAS_MAXIMAS)
            throw new IllegalArgumentException("Parcelas devem estar entre 1 e " + PARCELAS_MAXIMAS + ".");
        this.parcelas = parcelas;
    }

    /** @return valor de cada parcela (total / parcelas). */
    public double calcularValorParcela(double subtotal, double frete) {
        return arredondar(calcularTotal(subtotal, frete) / parcelas);
    }

    /**
     * Sem juros até 3x. A partir da 4ª parcela, juros compostos de 2% ao mês sobre os
     * meses que excedem a 3ª parcela: total * 1,02^(parcelas - 3).
     * (Interpretação adotada pelo grupo: justificar no relatório.)
     */
    @Override public double calcularTotal(double subtotal, double frete) {
        double total = subtotal + frete;
        if (parcelas > PARCELAS_SEM_JUROS)
            total *= Math.pow(1 + JUROS_MENSAL, parcelas - PARCELAS_SEM_JUROS);
        return arredondar(total);
    }
    @Override public boolean pagamentoImediato() {
        return true;
    }
    @Override public String getDescricao() {
        return "Cartão de crédito (" + parcelas + "x)";
    }
    @Override public String getTipo() {
        return "CARTAO";
    }
    @Override public String parametrosParaTexto() {
        return String.valueOf(parcelas);
    }
}
