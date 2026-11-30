package ecommerce.servico;

import ecommerce.excecao.EstoqueInsuficienteException;
import ecommerce.excecao.PedidoInvalidoException;
import ecommerce.excecao.PersistenciaException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.Carrinho;
import ecommerce.modelo.pagamento.FormaPagamento;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.pedido.Pedido;
import ecommerce.modelo.pedido.StatusPedido;
import ecommerce.modelo.produto.Produto;
import ecommerce.modelo.usuario.Cliente;
import ecommerce.persistencia.RepositorioPedidos;
import ecommerce.persistencia.RepositorioProdutos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serviço responsável pelo ciclo de vida completo dos pedidos: finalização de
 * compra, cancelamento com estorno de estoque, confirmação de pagamento de boleto,
 * atualização de status pelo administrador e consultas de pedidos.
 */
public class PedidoService {

    //Repositório responsável por armazenar, gerar IDs e persistir os pedidos
    private final RepositorioPedidos repoPedidos;
    private final RepositorioProdutos repoProdutos;

    public PedidoService(RepositorioPedidos repoPedidos, RepositorioProdutos repoProdutos) {
        if (repoPedidos == null) {
            throw new IllegalArgumentException("O repositório de pedidos não pode ser nulo.");
        }
        if (repoProdutos == null) {
            throw new IllegalArgumentException("O repositório de produtos não pode ser nulo.");
        }
        this.repoPedidos = repoPedidos;
        this.repoProdutos = repoProdutos;
    }

    /**
     * Finaliza a compra a partir do carrinho do cliente, valida e corrige o
     * estoque, cria o pedido com a forma de pagamento escolhida, persiste os
     * dados e limpa o carrinho.
     */
    public Pedido finalizarPedido(Cliente cliente, Carrinho carrinho, FormaPagamento forma)
            throws PedidoInvalidoException, EstoqueInsuficienteException, PersistenciaException {
        if (cliente == null) {
            throw new PedidoInvalidoException("Cliente não informado para a finalização do pedido.");
        }
        if (carrinho == null || carrinho.estaVazio()) {
            throw new PedidoInvalidoException("Não é possível finalizar um pedido com o carrinho vazio.");
        }
        if (forma == null) {
            throw new PedidoInvalidoException("Selecione uma forma de pagamento para finalizar o pedido.");
        }
        //cria lista com os itens do carrinho
        List<ItemPedido> itensCarrinho = carrinho.getItens();
        if (itensCarrinho == null || itensCarrinho.isEmpty()) {
            throw new PedidoInvalidoException("O carrinho não possui itens válidos para finalização.");
        }

        Map<String, Produto> produtosDoCatalogo = new HashMap<>();
        Map<String, Integer> quantidadesPorCodigo = new HashMap<>();
        //percorre os itens no carrinho atualizando os maps de produtos e quantidades
        for (ItemPedido item : itensCarrinho) {
            if (item == null || item.getProduto() == null) {
                throw new PedidoInvalidoException("O carrinho contém um item inválido.");
            }
            if (item.getQuantidade() <= 0) {
                throw new PedidoInvalidoException(
                        "Quantidade inválida para o produto \"" + item.getProduto().getNome() + "\".");
            }

            String codigo = item.getProduto().getCodigo();
            Produto produtoAtual = buscarProdutoNoCatalogoParaFinalizacao(codigo, item.getProduto().getNome());
            produtosDoCatalogo.put(codigo, produtoAtual);

            int quantidadeAcumulada = quantidadesPorCodigo.getOrDefault(codigo, 0) + item.getQuantidade();
            quantidadesPorCodigo.put(codigo, quantidadeAcumulada);
        }

        // Verifica a disponibilidade total de cada produto antes de modificar o estoque
        for (Map.Entry<String, Integer> entrada : quantidadesPorCodigo.entrySet()) {
            Produto produto = produtosDoCatalogo.get(entrada.getKey());
            int quantidadeSolicitada = entrada.getValue();

            //ProdutoDigital sempre retorna true; ProdutoFisico verifica o estoque.
            if (!produto.estaDisponivel(quantidadeSolicitada)) {
                throw new EstoqueInsuficienteException(
                        "Estoque insuficiente para o produto \"" + produto.getNome()
                                + "\" (" + produto.getCodigo() + "). Solicitado: "
                                + quantidadeSolicitada + ", disponível: " + produto.getEstoque() + ".");
            }
        }

        //baixa o estoque registrando o que foi efetivamente decrementado para
        //permitir a recuperacao em memória caso ocorra alguma falha na persistência.
        List<Map.Entry<Produto, Integer>> baixasRealizadas = new ArrayList<>();
        try {
            for (Map.Entry<String, Integer> entrada : quantidadesPorCodigo.entrySet()) {
                Produto produto = produtosDoCatalogo.get(entrada.getKey());
                int quantidade = entrada.getValue();

                //em produto físico decrementa o estoque; em digital é ignorado.
                produto.baixarEstoque(quantidade);
                baixasRealizadas.add(Map.entry(produto, quantidade));
            }

            // Cria cópia defensiva da lista de itens para que limpar o carrinho em seguida
            // não afete os itens armazenados dentro do Pedido
            List<ItemPedido> itensDoPedido = new ArrayList<>(itensCarrinho);
            int idPedido = repoPedidos.proximoId();
            Pedido novoPedido = new Pedido(idPedido, cliente, itensDoPedido, forma);

            // Persiste primeiro a atualização de estoque: se falhar aqui, o pedido ainda não
            // terá sido adicionado ao repositório de pedidos e o catch estorna o estoque.
            repoProdutos.salvar();
            repoPedidos.adicionar(novoPedido);
            repoPedidos.salvar();

            // Esvazia o carrinho somente após confirmar que tudo foi salvo com sucesso.
            carrinho.limpar();

            return novoPedido;
        } catch (EstoqueInsuficienteException | PersistenciaException | RuntimeException e) {
            // Estorna em memória todas as baixas feitas nesta tentativa para manter consistência.
            estornarBaixasEmMemoria(baixasRealizadas);
            throw e;
        }
    }

    /**
     * Cancela um pedido existente e devolve ao estoque
     * as quantidades dos produtos físicos adquiridos.
     */
    public void cancelarPedido(int idPedido) throws PedidoInvalidoException, PersistenciaException {
        Pedido pedido = repoPedidos.buscarPorId(idPedido);
        pedido.cancelar();

        // Devolve ao estoque cada item do pedido cancelado.
        List<ItemPedido> itens = pedido.getItens();
        if (itens != null) {
            for (ItemPedido item : itens) {
                if (item == null || item.getProduto() == null) {
                    continue;
                }
                // Tenta localizar a instância atual no repositório de produtos para garantir que
                // o estoque atualizado seja salvo corretamente. Caso o produto
                // tenha sido removido do catálogo após o pedido, não interrompe o cancelamento.
                Produto produtoAlvo = item.getProduto();
                String codigo = produtoAlvo.getCodigo();
                if (codigo != null && repoProdutos.existe(codigo)) {
                    try {
                        produtoAlvo = repoProdutos.buscarPorCodigo(codigo);
                    } catch (ProdutoNaoEncontradoException ignored) {
                    }
                }
                //em produto físico soma ao estoque; em digital é ignorado.
                produtoAlvo.devolverEstoque(item.getQuantidade());
            }
        }

        repoPedidos.salvar();
        repoProdutos.salvar();
    }

    /**
     * Registra a confirmação de pagamento de um pedido pendente padrao por boleto
     * alterando o seu status de aguardando para pago
     */
    public void confirmarPagamento(int idPedido) throws PedidoInvalidoException, PersistenciaException {
        Pedido pedido = repoPedidos.buscarPorId(idPedido);

        // Impede confirmar pagamento de pedidos já pagos, enviados, entregues ou cancelados.
        if (pedido.getStatus() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new PedidoInvalidoException(
                    "Não é possível confirmar o pagamento do pedido #" + idPedido
                            + ": apenas pedidos com status AGUARDANDO_PAGAMENTO podem ser confirmados "
                            + "(status atual: " + pedido.getStatus() + ").");
        }

        pedido.setStatus(StatusPedido.PAGO);
        repoPedidos.salvar();
    }

    /**
     * Atualiza a situação (status) de um pedido a partir da ação do administrador.
     */
    public void atualizarStatus(int idPedido, StatusPedido novoStatus)
            throws PedidoInvalidoException, PersistenciaException {
        if (novoStatus == null) {
            throw new PedidoInvalidoException("Informe um status válido para atualizar o pedido.");
        }

        Pedido pedido = repoPedidos.buscarPorId(idPedido);

        // Impede reativar "descancelar" um pedido já cancelado, pois o estoque dos itens
        // já foi restituído
        if (pedido.getStatus() == StatusPedido.CANCELADO) {
            throw new PedidoInvalidoException(
                    "O pedido #" + idPedido + " já está CANCELADO e não pode ter o status alterado.");
        }
        if (novoStatus == StatusPedido.CANCELADO) {
            cancelarPedido(idPedido);
            return;
        }

        // Evita reescrita desnecessária em disco caso o pedido já esteja no status escolhido.
        if (pedido.getStatus() == novoStatus) {
            return;
        }

        pedido.setStatus(novoStatus);
        repoPedidos.salvar();
    }

    //Busca um pedido pelo seu identificador numérico.
    public Pedido buscarPorId(int idPedido) throws PedidoInvalidoException {
        return repoPedidos.buscarPorId(idPedido);
    }

    //Retorna todos os pedidos registrados no sistema.
    public List<Pedido> listarTodos() {
        List<Pedido> todos = repoPedidos.listarTodos();
        return todos == null ? new ArrayList<>() : new ArrayList<>(todos);
    }

    //Retorna os pedidos realizados por um cliente específico
    public List<Pedido> listarPorCliente(Cliente cliente) {
        if (cliente == null || cliente.getLogin() == null || cliente.getLogin().trim().isEmpty()) {
            return new ArrayList<>();
        }
        List<Pedido> doCliente = repoPedidos.listarPorCliente(cliente.getLogin());
        return doCliente == null ? new ArrayList<>() : new ArrayList<>(doCliente);
    }

    //Obtém a instância atual do produto no repositório durante a finalização do pedido.

    private Produto buscarProdutoNoCatalogoParaFinalizacao(String codigo, String nomeProduto)
            throws PedidoInvalidoException {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new PedidoInvalidoException("Produto do carrinho possui código inválido.");
        }
        try {
            return repoProdutos.buscarPorCodigo(codigo.trim());
        } catch (ProdutoNaoEncontradoException e) {
            throw new PedidoInvalidoException(
                    "O produto \"" + nomeProduto + "\" (" + codigo
                            + ") não está mais disponível no catálogo.");
        }
    }

    /**
     * Reverte em memória as baixas de estoque realizadas durante uma finalização que
     * falhou antes de ser concluída.
     */
    private void estornarBaixasEmMemoria(List<Map.Entry<Produto, Integer>> baixasRealizadas) {
        for (Map.Entry<Produto, Integer> baixa : baixasRealizadas) {
            baixa.getKey().devolverEstoque(baixa.getValue());
        }
    }
}
