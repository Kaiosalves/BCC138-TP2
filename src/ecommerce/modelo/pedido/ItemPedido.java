package ecommerce.modelo.pedido;

import ecommerce.modelo.produto.Produto;

/** Item de um carrinho/pedido: produto + quantidade (+ preço no momento da compra). */
public class ItemPedido {

    private final Produto produto;
    private int quantidade;
    private final double precoUnitario;

    /** Cria o item com o preço ATUAL do produto (uso no carrinho). */
    public ItemPedido(Produto produto, int quantidade) {
        this(produto, quantidade, semNulo(produto).getPreco());
    }

    /** Cria o item com um preço já definido (uso ao recarregar pedidos antigos do arquivo). */
    public ItemPedido(Produto produto, int quantidade, double precoUnitario) {
        this.produto = semNulo(produto);
        if (precoUnitario <= 0)
            throw new IllegalArgumentException("Preço unitário deve ser maior que zero.");
        this.precoUnitario = precoUnitario;
        setQuantidade(quantidade);
    }

    private static Produto semNulo(Produto produto) {
        if (produto == null)
            throw new IllegalArgumentException("Produto não pode ser nulo.");
        return produto;
    }

    public Produto getProduto() {
        return produto;
    }
    public int getQuantidade() {
        return quantidade;
    }
    /** @throws IllegalArgumentException se quantidade menor que 1. */
    public final void setQuantidade(int quantidade) {
        if (quantidade < 1)
            throw new IllegalArgumentException("Quantidade deve ser no mínimo 1.");
        this.quantidade = quantidade;
    }
    public double getPrecoUnitario() {
        return precoUnitario;
    }

    /** @return precoUnitario * quantidade. */
    public double calcularSubtotal() {
        return precoUnitario * quantidade;
    }

    /** @return frete variável deste item (delega ao produto: POLIMORFISMO). */
    public double calcularFreteVariavel() {
        return produto.calcularFreteVariavel(quantidade);
    }

    @Override
    public String toString() {
        return produto + " | Quantidade: " + quantidade;
    }
}
