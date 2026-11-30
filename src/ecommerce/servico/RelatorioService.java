package ecommerce.servico;

import ecommerce.modelo.pagamento.FormaPagamento;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.pedido.Pedido;
import ecommerce.modelo.pedido.StatusPedido;
import ecommerce.modelo.produto.Produto;
import ecommerce.modelo.produto.ProdutoFisico;
import ecommerce.persistencia.RepositorioPedidos;
import ecommerce.persistencia.RepositorioProdutos;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Serviço responsável pela geração de relatórios
 * consolidados para o perfil Administrador.
 */
public class RelatorioService {

    //Limite padrão utilizado na seção de alerta de estoque baixo do relatório geral.
    public static final int LIMITE_ESTOQUE_BAIXO_PADRAO = 5;

    //Locale brasileiro reutilizado na formatação de valores monetários (R$ 0,00) no relatorio
    private static final Locale LOCALE_PT_BR = Locale.forLanguageTag("pt-BR");
    private final RepositorioPedidos repoPedidos;
    private final RepositorioProdutos repoProdutos;

    public RelatorioService(RepositorioPedidos repoPedidos, RepositorioProdutos repoProdutos) {
        if (repoPedidos == null) {
            throw new IllegalArgumentException("O repositório de pedidos não pode ser nulo.");
        }
        if (repoProdutos == null) {
            throw new IllegalArgumentException("O repositório de produtos não pode ser nulo.");
        }
        this.repoPedidos = repoPedidos;
        this.repoProdutos = repoProdutos;
    }

    //Calcula o faturamento total considerando todos os pedidos não cancelados.
    public double faturamentoTotal() {
        double total = 0.0;
        List<Pedido> pedidos = repoPedidos.listarTodos();
        if (pedidos == null) {
            return total;
        }
        //percorre cada pedido
        for (Pedido pedido : pedidos) {
            // Exclui pedidos cancelados e soma o valor final
            if (pedido != null && pedido.getStatus() != StatusPedido.CANCELADO) {
                total += pedido.calcularTotal();
            }
        }
        return FormaPagamento.arredondar(total);
    }

    //Contabiliza a quantidade de pedidos agrupada por cada status
    public Map<StatusPedido, Integer> pedidosPorStatus() {
        Map<StatusPedido, Integer> contagem = new EnumMap<>(StatusPedido.class);

        //inicia todos os status possíveis com zero
        for (StatusPedido status : StatusPedido.values()) {
            contagem.put(status, 0);
        }
        //cria lista com todos os pedidos
        List<Pedido> pedidos = repoPedidos.listarTodos();
        if (pedidos == null) {
            return contagem;
        }
        //percorre a lista de pedidos atualizando a contagem da quantidade de pedidos
        for (Pedido pedido : pedidos) {
            if (pedido != null && pedido.getStatus() != null) {
                StatusPedido status = pedido.getStatus();
                contagem.put(status, contagem.get(status) + 1);
            }
        }
        return contagem;
    }

    /**
     * Calcula a quantidade total vendida de cada produto, por código considerando
     * apenas pedidos não cancelados.
     */
    public Map<String, Integer> quantidadeVendidaPorProduto() {
        //instancia um mapa em arvore para os vendidos e uma lista com todos os pedidos
        Map<String, Integer> vendidos = new TreeMap<>();
        List<Pedido> pedidos = repoPedidos.listarTodos();
        if (pedidos == null) {
            return vendidos;
        }

        for (Pedido pedido : pedidos) {
            // Ignora pedidos nulos ou cancelados
            if (pedido == null || pedido.getStatus() == StatusPedido.CANCELADO) {
                continue;
            }
            //cria uma lista com os itens de cada pedido
            List<ItemPedido> itens = pedido.getItens();
            if (itens == null) {
                continue;
            }
            //para cada item da lista de itens do pedido extrai o codigo
            for (ItemPedido item : itens) {
                if (item == null || item.getProduto() == null || item.getProduto().getCodigo() == null) {
                    continue;
                }
                //armazena o codigo do produto
                String codigo = item.getProduto().getCodigo();
                //busca se o codigo ja esta na arvore ou retorna 0, e adiciona qtd atual na quantidade antiga
                vendidos.put(codigo, vendidos.getOrDefault(codigo, 0) + item.getQuantidade());
            }
        }
        return vendidos;
    }

    //Lista os produtos físicos cujo estoque atual está estritamente abaixo do limite
    public List<Produto> produtosComEstoqueBaixo(int limite) {
        if (limite < 0) {
            throw new IllegalArgumentException("O limite de estoque baixo não pode ser negativo.");
        }

        List<Produto> estoqueBaixo = new ArrayList<>();
        List<Produto> produtos = repoProdutos.listarTodos();
        if (produtos == null) {
            return estoqueBaixo;
        }

        for (Produto produto : produtos) {
            // Filtra apenas produtos físicos
            if (produto instanceof ProdutoFisico fisico) {
                // Regra definida: estritamente menor que o limite informado.
                if (fisico.getEstoque() < limite) {
                    estoqueBaixo.add(fisico);
                }
            }
        }
        return estoqueBaixo;
    }

    /**
     * Gera um relatório gerencial completo em formato textual para exibição
     * na interface, usando o limite padrão de estoque baixo.
     */
    public String gerarRelatorioGeral() {
        return gerarRelatorioGeral(LIMITE_ESTOQUE_BAIXO_PADRAO);
    }

    /**
     * Gera um relatório gerencial completo em formato textual para exibição
     * na interface, respeitando o limite de estoque baixo informado.
     */
    public String gerarRelatorioGeral(int limiteEstoqueBaixo) {
        // Reaproveita os cálculos que os outros métodos desta classe já fazem
        double faturamento = faturamentoTotal();
        Map<StatusPedido, Integer> porStatus = pedidosPorStatus();
        Map<String, Integer> vendidos = quantidadeVendidaPorProduto();
        List<Produto> estoqueBaixo = produtosComEstoqueBaixo(limiteEstoqueBaixo);

        // Usa StringBuilder para ir juntando as linhas sem criar várias Strings em loop
        StringBuilder relatorio = new StringBuilder("=== RELATÓRIO GERAL DA LOJA ===\n\n");

        //Faturamento total dos pedidos não cancelados (formato brasileiro R$ 0,00)
        relatorio.append("Faturamento total (não cancelados): ")
                .append(String.format(LOCALE_PT_BR, "R$ %.2f", faturamento))
                .append("\n\n");

        //Pedidos agrupados por status
        relatorio.append("--- Pedidos por Status ---\n");
        for (StatusPedido status : porStatus.keySet()) {
            int qtd = porStatus.get(status);
            relatorio.append(status).append(": ").append(qtd).append("\n");
        }
        relatorio.append("\n");

        //Quantidade vendida por produto (pedidos não cancelados)
        relatorio.append("--- Quantidade Vendida por Produto ---\n");
        if (vendidos.isEmpty()) {
            relatorio.append("Nenhuma venda registrada.\n");
        } else {
            for (String codigo : vendidos.keySet()) {
                int qtd = vendidos.get(codigo);
                relatorio.append("Código ").append(codigo).append(": ")
                        .append(qtd).append(" unidade(s)\n");
            }
        }
        relatorio.append("\n");

        //Alerta de produtos físicos com estoque baixo
        relatorio.append("--- Estoque Baixo (menos de ")
                .append(limiteEstoqueBaixo).append(" un.) ---\n");
        if (estoqueBaixo.isEmpty()) {
            relatorio.append("Nenhum produto físico com estoque baixo.\n");
        } else {
            for (Produto produto : estoqueBaixo) {
                relatorio.append(produto.getCodigo()).append(" - ").append(produto.getNome())
                        .append(" (Estoque: ").append(produto.getEstoque()).append(")\n");
            }
        }

        return relatorio.toString();
    }
}
