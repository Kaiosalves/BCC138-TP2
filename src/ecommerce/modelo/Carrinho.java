package ecommerce.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ecommerce.excecao.EstoqueInsuficienteException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.pagamento.FormaPagamento;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.produto.Produto;

/** Carrinho de compras de um cliente (COLEÇÃO de ItemPedido). */
public class Carrinho {

    private static final double FRETE_FIXO = 5.0;
    private static final double SUBTOTAL_FRETE_GRATIS = 300.0;

    private final List<ItemPedido> itens;

    public Carrinho() {
        itens = new ArrayList<>();
    }

    private ItemPedido buscarItem(String codigoProduto) throws ProdutoNaoEncontradoException {
        return itens.stream()
                .filter(item -> item.getProduto().getCodigo().equals(codigoProduto))
                .findFirst()
                .orElseThrow(() -> new ProdutoNaoEncontradoException(
                        "Produto não está no carrinho: " + codigoProduto));
    }

    /**
     * Adiciona (ou soma à quantidade existente), respeitando o estoque.
     * @throws IllegalArgumentException se produto nulo ou quantidade < 1
     */
    public void adicionar(Produto produto, int quantidade) throws EstoqueInsuficienteException {
        if (produto == null || quantidade <= 0)
            throw new IllegalArgumentException("Produto ou quantidade inválidos.");

        ItemPedido existente = itens.stream()
                .filter(item -> item.getProduto().getCodigo().equals(produto.getCodigo()))
                .findFirst()
                .orElse(null);

        int novaQuantidade = quantidade + (existente != null ? existente.getQuantidade() : 0);

        // estaDisponivel é polimórfico: físico confere o estoque, digital sempre aceita.
        if (!produto.estaDisponivel(novaQuantidade))
            throw new EstoqueInsuficienteException(
                    "Estoque insuficiente para '" + produto.getNome() + "'.");

        if (existente != null)
            existente.setQuantidade(novaQuantidade);
        else
            itens.add(new ItemPedido(produto, quantidade));
    }

    /** Remove o produto do carrinho. */
    public void remover(String codigoProduto) throws ProdutoNaoEncontradoException {
        itens.remove(buscarItem(codigoProduto));
    }

    /** Altera a quantidade de um item, respeitando o estoque. Quantidade <= 0 remove o item. */
    public void alterarQuantidade(String codigoProduto, int novaQuantidade)
            throws ProdutoNaoEncontradoException, EstoqueInsuficienteException {
        ItemPedido item = buscarItem(codigoProduto);

        if (novaQuantidade <= 0) {
            itens.remove(item);
            return;
        }
        if (!item.getProduto().estaDisponivel(novaQuantidade))
            throw new EstoqueInsuficienteException(
                    "Estoque insuficiente para '" + item.getProduto().getNome() + "'.");

        item.setQuantidade(novaQuantidade);
    }

    public double calcularSubtotal() {
        double valor = 0;
        for (ItemPedido it : itens) {
            valor += it.calcularSubtotal();
        }
        return FormaPagamento.arredondar(valor);
    }

    /**
     * Calcula o frete estimado para os itens atuais do carrinho usando polimorfismo:
     * R$ 5,00 fixos + R$ 2,00/kg para produtos físicos; grátis se subtotal >= R$ 300,00
     * ou se houver apenas produtos digitais.
     */
    public double calcularFreteEstimado() {
        if (itens.isEmpty() || calcularSubtotal() >= SUBTOTAL_FRETE_GRATIS) {
            return 0.0;
        }
        boolean exigeEntrega = false;
        double variavel = 0.0;
        for (ItemPedido item : itens) {
            if (item.getProduto().exigeEntrega()) {
                exigeEntrega = true;
                variavel += item.calcularFreteVariavel();
            }
        }
        return exigeEntrega ? FormaPagamento.arredondar(FRETE_FIXO + variavel) : 0.0;
    }

    public boolean estaVazio() {
        return itens.isEmpty();
    }

    public void limpar() {
        itens.clear();
    }

    /** @return cópia imutável dos itens (ENCAPSULAMENTO). */
    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(new ArrayList<>(itens));
    }
}
