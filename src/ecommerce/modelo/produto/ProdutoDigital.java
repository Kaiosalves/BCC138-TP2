package ecommerce.modelo.produto;

import java.util.Locale;

/** Produto digital: tamanho do arquivo, link de download e estoque ilimitado. */
public class ProdutoDigital extends Produto {

    private double tamanhoMb;
    private String linkDownload;

    public ProdutoDigital(String codigo, String nome, String descricao,
                          String categoria, double preco, double tamanhoMb, String linkDownload) {
        super(codigo, nome, descricao, categoria, preco, 0);
        setTamanhoMb(tamanhoMb);
        setLinkDownload(linkDownload);
    }

    public double getTamanhoMb() {
        return tamanhoMb;
    }
    public final void setTamanhoMb(double tamanhoMb) {
        if (tamanhoMb < 0)
            throw new IllegalArgumentException("Tamanho negativo não permitido.");
        this.tamanhoMb = tamanhoMb;
    }
    public String getLinkDownload() {
        return linkDownload;
    }
    public final void setLinkDownload(String linkDownload) {
        this.linkDownload = validarTexto(linkDownload, "Link de download");
    }

    @Override public boolean temEstoqueLimitado() {
        return false;
    }
    @Override public boolean estaDisponivel(int quantidade) {
        return quantidade > 0;
    }
    @Override public double calcularFreteVariavel(int quantidade) {
        return 0;
    }
    @Override public boolean exigeEntrega() {
        return false;
    }
    @Override public String getTipo() {
        return "DIGITAL";
    }
    /** Estoque ilimitado: não há o que baixar. */
    @Override public void baixarEstoque(int quantidade) {
        // intencionalmente vazio
    }
    /** Estoque ilimitado: não há o que devolver. */
    @Override public void devolverEstoque(int quantidade) {
        // intencionalmente vazio
    }
    @Override public String atributosEspecificosParaTexto() {
        return String.format(Locale.US, "%.2f%s%s", tamanhoMb, SEPARADOR, linkDownload);
    }
}
