package ecommerce.modelo.pagamento;

/** Pix: 5% de desconto sobre o total do pedido. */
public class Pix extends FormaPagamento {

    private static final double DESCONTO = 0.05;

    @Override public double calcularTotal(double subtotal, double frete) {
        return arredondar((subtotal + frete) * (1 - DESCONTO));
    }
    @Override public boolean pagamentoImediato() {
        return true;
    }
    @Override public String getDescricao() {
        return "Pix (5% de desconto)";
    }
    @Override public String getTipo() {
        return "PIX";
    }
    @Override public String parametrosParaTexto() {
        return "";
    }
}
