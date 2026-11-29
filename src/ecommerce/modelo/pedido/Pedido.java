package ecommerce.modelo.pedido;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import ecommerce.excecao.PedidoInvalidoException;
import ecommerce.modelo.pagamento.FormaPagamento;
import ecommerce.modelo.usuario.Cliente;

/** Pedido finalizado por um cliente. Concentra as regras de frete e total. */
public class Pedido {

    private static final double FRETE_FIXO = 5.0;
    private static final double SUBTOTAL_FRETE_GRATIS = 300.0;
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private int id;
    private Cliente cliente;
    private List<ItemPedido> itens;
    private FormaPagamento formaPagamento;
    private StatusPedido status;
    private LocalDateTime dataCriacao;

    /**
     * Novo pedido: data = agora; status inicial PAGO (Pix/cartão) ou AGUARDANDO_PAGAMENTO (boleto).
     */
    public Pedido(int id, Cliente cliente, List<ItemPedido> itens, FormaPagamento formaPagamento) {
        this(id, cliente, itens, formaPagamento,
                statusInicial(formaPagamento), LocalDateTime.now());
    }

    /** Pedido já existente (dados iniciais / leitura do arquivo): status e data restaurados. */
    public Pedido(int id, Cliente cliente, List<ItemPedido> itens, FormaPagamento formaPagamento,
                  StatusPedido status, LocalDateTime dataCriacao) {
        setId(id);
        setCliente(cliente);
        setItens(itens);
        setFormaPagamento(formaPagamento);
        setStatus(status);
        setDataCriacao(dataCriacao);
    }

    private static StatusPedido statusInicial(FormaPagamento forma) {
        if (forma == null)
            throw new IllegalArgumentException("Forma de pagamento inválida.");
        return forma.pagamentoImediato() ? StatusPedido.PAGO : StatusPedido.AGUARDANDO_PAGAMENTO;
    }

    /** @return soma dos subtotais dos itens. */
    public double calcularSubtotal() {
        double soma = 0;
        for (ItemPedido item : itens) {
            soma += item.calcularSubtotal();
        }
        return FormaPagamento.arredondar(soma);
    }

    /**
     * Frete do pedido: R$ 5,00 fixos (se houver item com entrega) + soma dos fretes variáveis;
     * grátis se subtotal >= R$ 300,00; zero se só houver produtos digitais.
     */
    public double calcularFrete() {
        boolean temEntrega = false;
        double variavel = 0;
        for (ItemPedido item : itens) {
            if (item.getProduto().exigeEntrega()) {
                temEntrega = true;
                variavel += item.calcularFreteVariavel();
            }
        }
        if (!temEntrega || calcularSubtotal() >= SUBTOTAL_FRETE_GRATIS)
            return 0;
        return FormaPagamento.arredondar(FRETE_FIXO + variavel);
    }

    /** @return valor final = formaPagamento.calcularTotal(subtotal, frete). */
    public double calcularTotal() {
        return formaPagamento.calcularTotal(calcularSubtotal(), calcularFrete());
    }

    /** Cancela o pedido, se a regra de status permitir. (A devolução ao estoque é feita pelo serviço.) */
    public void cancelar() throws PedidoInvalidoException {
        if (!status.permiteCancelamento())
            throw new PedidoInvalidoException(
                    "Pedido " + id + " não pode ser cancelado no status " + status + ".");
        setStatus(StatusPedido.CANCELADO);
    }

    /** @return resumo textual (itens, quantidades, valores e pagamento) para exibir na finalização. */
    public String gerarResumo() {
        StringBuilder sb = new StringBuilder();
        for (ItemPedido item : itens) {
            sb.append(String.format(PT_BR, "%s x%d  -  R$ %.2f%n",
                    item.getProduto().getNome(), item.getQuantidade(), item.calcularSubtotal()));
        }
        sb.append(String.format(PT_BR, "Subtotal: R$ %.2f%n", calcularSubtotal()));
        sb.append(String.format(PT_BR, "Frete: R$ %.2f%n", calcularFrete()));
        sb.append("Pagamento: ").append(formaPagamento.getDescricao()).append('\n');
        sb.append(String.format(PT_BR, "Total: R$ %.2f", calcularTotal()));
        return sb.toString();
    }

    public int getId() {
        return id;
    }
    public Cliente getCliente() {
        return cliente;
    }
    /** @return visão imutável dos itens. */
    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(itens);
    }
    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }
    public StatusPedido getStatus() {
        return status;
    }
    public final void setStatus(StatusPedido status) {
        if (status == null)
            throw new IllegalArgumentException("Status inválido.");
        this.status = status;
    }
    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    /**
     * Linha do pedidos.txt:
     * id;loginCliente;tipoPagamento;paramsPagamento;STATUS;dataISO;cod:qtd:preco|cod:qtd:preco
     */
    public String paraLinhaTexto() {
        String itensTxt = itens.stream()
                .map(i -> String.format(Locale.US, "%s:%d:%.2f",
                        i.getProduto().getCodigo(), i.getQuantidade(), i.getPrecoUnitario()))
                .collect(Collectors.joining("|"));
        return String.join(";",
                String.valueOf(id),
                cliente.getLogin(),
                formaPagamento.getTipo(),
                formaPagamento.parametrosParaTexto(),
                status.name(),
                dataCriacao.toString(),
                itensTxt);
    }

    public final void setId(int id) {
        if (id < 0)
            throw new IllegalArgumentException("ID inválido.");
        this.id = id;
    }

    public final void setCliente(Cliente cliente) {
        if (cliente == null)
            throw new IllegalArgumentException("Cliente inválido.");
        this.cliente = cliente;
    }

    public final void setItens(List<ItemPedido> itens) {
        if (itens == null || itens.isEmpty())
            throw new IllegalArgumentException("O pedido precisa ter ao menos um item.");
        this.itens = new ArrayList<>(itens);
    }

    public final void setFormaPagamento(FormaPagamento formaPagamento) {
        if (formaPagamento == null)
            throw new IllegalArgumentException("Forma de pagamento inválida.");
        this.formaPagamento = formaPagamento;
    }

    public final void setDataCriacao(LocalDateTime dataCriacao) {
        if (dataCriacao == null)
            throw new IllegalArgumentException("Data inválida.");
        this.dataCriacao = dataCriacao;
    }
}
