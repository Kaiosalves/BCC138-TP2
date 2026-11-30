
package ecommerce.persistencia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import ecommerce.excecao.PedidoInvalidoException;
import ecommerce.excecao.PersistenciaException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.pagamento.BoletoBancario;
import ecommerce.modelo.pagamento.CartaoCredito;
import ecommerce.modelo.pagamento.FormaPagamento;
import ecommerce.modelo.pagamento.Pix;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.pedido.Pedido;
import ecommerce.modelo.pedido.StatusPedido;
import ecommerce.modelo.produto.Produto;
import ecommerce.modelo.usuario.Cliente;
import ecommerce.modelo.usuario.Usuario;

/** Guarda os pedidos (Map id -> Pedido) e sincroniza com pedidos.txt. */
public class RepositorioPedidos {

    private static final String SEPARADOR = ";";
    private static final String SEPARADOR_ITENS = "|";

    private Map<Integer, Pedido> pedidos;
    private String caminhoArquivo;
    private RepositorioUsuarios repoUsuarios;   // para reconstruir o cliente de cada pedido
    private RepositorioProdutos repoProdutos;   // para reconstruir os itens de cada pedido

    public RepositorioPedidos(String caminhoArquivo, RepositorioUsuarios repoUsuarios,
                              RepositorioProdutos repoProdutos) {
        this.caminhoArquivo = caminhoArquivo;
        this.repoUsuarios = repoUsuarios;
        this.repoProdutos = repoProdutos;
        this.pedidos = new TreeMap<>();   // ordenado por id
    }

    /**
     * Lê o arquivo e popula o mapa. Se o arquivo ainda não existe, o repositório fica vazio.
     * ATENÇÃO: os repositórios de usuários e de produtos precisam ser carregados ANTES.
     */
    public void carregar() throws PersistenciaException {
        Path caminho = Paths.get(caminhoArquivo);
        if (!Files.exists(caminho)) {
            pedidos = new TreeMap<>();
            return;
        }

        List<String> linhas;
        try {
            linhas = Files.readAllLines(caminho, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler '" + caminhoArquivo + "': " + e.getMessage());
        }

        Map<Integer, Pedido> lidos = new TreeMap<>();
        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.trim().isEmpty())
                continue;
            try {
                Pedido pedido = linhaParaPedido(linha);
                if (lidos.containsKey(pedido.getId()))
                    throw new PersistenciaException("id de pedido duplicado: " + pedido.getId());
                lidos.put(pedido.getId(), pedido);
            } catch (PersistenciaException e) {
                throw new PersistenciaException(
                        "'" + caminhoArquivo + "', linha " + (i + 1) + ": " + e.getMessage());
            }
        }
        pedidos = lidos;
    }

    /** Grava todos os pedidos no arquivo (cria a pasta, se necessário). */
    public void salvar() throws PersistenciaException {
        List<String> linhas = new ArrayList<>();
        for (Pedido pedido : pedidos.values()) {
            linhas.add(pedido.paraLinhaTexto());
        }
        try {
            Path caminho = Paths.get(caminhoArquivo);
            Path pasta = caminho.toAbsolutePath().getParent();
            if (pasta != null)
                Files.createDirectories(pasta);
            Files.write(caminho, linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao gravar '" + caminhoArquivo + "': " + e.getMessage());
        }
    }

    /** @throws IllegalArgumentException se o pedido for nulo ou o id já existir. */
    public void adicionar(Pedido pedido) {
        if (pedido == null)
            throw new IllegalArgumentException("Pedido não pode ser nulo.");
        if (pedidos.containsKey(pedido.getId()))
            throw new IllegalArgumentException("Já existe um pedido com o id " + pedido.getId() + ".");
        pedidos.put(pedido.getId(), pedido);
    }

    public Pedido buscarPorId(int id) throws PedidoInvalidoException {
        Pedido pedido = pedidos.get(id);
        if (pedido == null)
            throw new PedidoInvalidoException("Pedido não encontrado: " + id);
        return pedido;
    }

    /** @return cópia da lista de pedidos, em ordem de id. */
    public List<Pedido> listarTodos() {
        return new ArrayList<>(pedidos.values());
    }

    /** @return pedidos do cliente com o login informado, em ordem de id. */
    public List<Pedido> listarPorCliente(String loginCliente) {
        List<Pedido> resultado = new ArrayList<>();
        for (Pedido pedido : pedidos.values()) {
            if (pedido.getCliente().getLogin().equals(loginCliente))
                resultado.add(pedido);
        }
        return resultado;
    }

    /** @return próximo id disponível (maior id existente + 1; começa em 1). */
    public int proximoId() {
        int maior = 0;
        for (int id : pedidos.keySet()) {
            if (id > maior)
                maior = id;
        }
        return maior + 1;
    }

    /**
     * Converte uma linha do .txt em Pedido.
     * Formato: id;loginCliente;tipoPagamento;paramsPagamento;STATUS;dataISO;cod:qtd:preco|cod:qtd:preco
     */
    private Pedido linhaParaPedido(String linha) throws PersistenciaException {
        String[] c = linha.split(SEPARADOR, -1);   // -1 mantém os params vazios (Pix/boleto)
        if (c.length != 7)
            throw new PersistenciaException("pedido deve ter 7 campos, encontrados " + c.length);

        try {
            int id = Integer.parseInt(c[0].trim());

            String login = c[1].trim();
            Usuario usuario = repoUsuarios.buscarPorLogin(login);
            if (usuario == null)
                throw new PersistenciaException("cliente inexistente: '" + login + "'");
            if (!(usuario instanceof Cliente))
                throw new PersistenciaException("o usuário '" + login + "' não é um cliente");
            Cliente cliente = (Cliente) usuario;   // DOWNCASTING (Usuario -> Cliente)

            FormaPagamento forma = criarFormaPagamento(c[2].trim(), c[3].trim());
            StatusPedido status = StatusPedido.valueOf(c[4].trim());
            LocalDateTime data = LocalDateTime.parse(c[5].trim());
            List<ItemPedido> itens = lerItens(c[6].trim());

            return new Pedido(id, cliente, itens, forma, status, data);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            // inclui NumberFormatException, status inexistente e as validações do modelo
            throw new PersistenciaException("dados inválidos: " + e.getMessage());
        }
    }

    /** Reconstrói a forma de pagamento a partir do rótulo e dos parâmetros gravados. */
    private FormaPagamento criarFormaPagamento(String tipo, String parametros) throws PersistenciaException {
        switch (tipo) {
            case "PIX":
                return new Pix();
            case "BOLETO":
                return new BoletoBancario();
            case "CARTAO":
                return new CartaoCredito(Integer.parseInt(parametros));   // parametros = nº de parcelas
            default:
                throw new PersistenciaException("forma de pagamento desconhecida: '" + tipo + "'");
        }
    }

    /** Reconstrói os itens a partir de "cod:qtd:preco|cod:qtd:preco". */
    private List<ItemPedido> lerItens(String texto) throws PersistenciaException {
        List<ItemPedido> itens = new ArrayList<>();
        if (texto.isEmpty())
            return itens;   // o construtor de Pedido rejeita pedido sem itens

        for (String parte : texto.split("\\" + SEPARADOR_ITENS)) {
            // lê de trás para frente, assim um ':' dentro do código não quebra a leitura
            int posPreco = parte.lastIndexOf(':');
            int posQuantidade = posPreco > 0 ? parte.lastIndexOf(':', posPreco - 1) : -1;
            if (posQuantidade <= 0)
                throw new PersistenciaException("item mal formatado: '" + parte + "'");

            String codigo = parte.substring(0, posQuantidade).trim();
            int quantidade = Integer.parseInt(parte.substring(posQuantidade + 1, posPreco).trim());
            double preco = Double.parseDouble(parte.substring(posPreco + 1).trim());

            Produto produto;
            try {
                produto = repoProdutos.buscarPorCodigo(codigo);
            } catch (ProdutoNaoEncontradoException e) {
                throw new PersistenciaException("produto do pedido não existe mais no catálogo: '" + codigo + "'");
            }
            // usa o preço gravado no pedido, não o preço atual do produto
            itens.add(new ItemPedido(produto, quantidade, preco));
        }
        return itens;
    }
}
