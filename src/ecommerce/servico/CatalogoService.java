package ecommerce.servico;

import ecommerce.excecao.PersistenciaException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.pedido.Pedido;
import ecommerce.modelo.produto.Produto;
import ecommerce.modelo.produto.ProdutoDigital;
import ecommerce.persistencia.RepositorioPedidos;
import ecommerce.persistencia.RepositorioProdutos;
import java.util.ArrayList;
import java.util.List;

/**
 * Serviço responsável pelas operações de gerenciamento e consultas
 * sobre o catálogo de produtos da loja virtual.
 */
public class CatalogoService {
    private final RepositorioProdutos repoProdutos;
    private final RepositorioPedidos repoPedidos;

    /**
     * Cria o serviço de catálogo recebendo o repositório de produtos por injeção
     * de dependência.
     */
    public CatalogoService(RepositorioProdutos repoProdutos) {
        this(repoProdutos, null);
    }

    /**
     * Cria o serviço de catálogo com referência opcional ao repositório de pedidos
     * para garantir integridade referencial ao remover produtos.
     */
    public CatalogoService(RepositorioProdutos repoProdutos, RepositorioPedidos repoPedidos) {
        if (repoProdutos == null) {
            throw new IllegalArgumentException("O repositório de produtos não pode ser nulo.");
        }
        this.repoProdutos = repoProdutos;
        this.repoPedidos = repoPedidos;
    }

     //Cadastra um novo produto (físico ou digital) no catálogo e persiste a alteração.
    public void cadastrar(Produto produto) throws PersistenciaException {
        String codigo = extrairCodigoValido(produto);
        validarTextosParaPersistencia(produto);

        // Verifica duplicidade antes de inserir
        if (repoProdutos.existe(codigo)) {
            throw new IllegalArgumentException(
                    "Já existe um produto cadastrado com o código \"" + codigo + "\".");
        }
        repoProdutos.adicionar(produto);
        repoProdutos.salvar();
    }


    //Atualiza os dados de um produto já existente no catálogo e persiste a alteração.
    public void alterar(Produto produto) throws ProdutoNaoEncontradoException, PersistenciaException {
        String codigo = extrairCodigoValido(produto);
        validarTextosParaPersistencia(produto);

        // Garante que a operação de alteração não crie um registro novo indevidamente.
        if (!repoProdutos.existe(codigo)) {
            throw new ProdutoNaoEncontradoException(
                    "Produto com código \"" + codigo + "\" não encontrado para alteração.");
        }
        repoProdutos.atualizar(produto);
        repoProdutos.salvar();
    }


     //Remove um produto do catálogo a partir do seu código e persiste a remoção.
    public void remover(String codigo) throws ProdutoNaoEncontradoException, PersistenciaException {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new ProdutoNaoEncontradoException("Informe um código de produto válido para remoção.");
        }
        String codigoNormalizado = codigo.trim();
        if (!repoProdutos.existe(codigoNormalizado)) {
            throw new ProdutoNaoEncontradoException("Produto não encontrado: " + codigoNormalizado);
        }
        if (estaVinculadoAPedido(codigoNormalizado)) {
            throw new IllegalArgumentException(
                    "Não é possível remover o produto \"" + codigoNormalizado
                            + "\" pois ele está vinculado a um ou mais pedidos registrados.");
        }
        repoProdutos.remover(codigoNormalizado);
        repoProdutos.salvar();
    }

    /** Verifica se algum pedido registrado referencia o código informado. */
    private boolean estaVinculadoAPedido(String codigo) {
        if (repoPedidos == null) {
            return false;
        }
        for (Pedido pedido : repoPedidos.listarTodos()) {
            for (ItemPedido item : pedido.getItens()) {
                if (item.getProduto() != null && codigo.equals(item.getProduto().getCodigo())) {
                    return true;
                }
            }
        }
        return false;
    }


    //Busca um produto específico pelo seu código identificador.
    public Produto buscarPorCodigo(String codigo) throws ProdutoNaoEncontradoException {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new ProdutoNaoEncontradoException("Informe um código de produto válido para busca.");
        }
        return repoProdutos.buscarPorCodigo(codigo.trim());
    }

    //Retorna todos os produtos cadastrados no catálogo, independentemente do estoque.
    public List<Produto> listarTodos() {
        List<Produto> todos = repoProdutos.listarTodos();
        // Retorna cópia defensiva para preservar o encapsulamento da coleção interna do repositório.
        return todos == null ? new ArrayList<>() : new ArrayList<>(todos);
    }

    //Retorna apenas os produtos atualmente disponíveis para compra pelo cliente.
    public List<Produto> listarDisponiveis() {
        //Instancia a lista.
        List<Produto> disponiveis = new ArrayList<>();

        for (Produto produto : listarTodos()) {
            //ProdutoDigital sempre retorna true; ProdutoFisico verifica estoque.
            if (produto != null && produto.estaDisponivel(1)) {
                disponiveis.add(produto);
            }
        }
        return disponiveis;
    }

    /**
     * Busca produtos pertencentes exatamente à categoria informada, ignorando
     * diferenças entre maiúsculas e minúsculas.
     */
    public List<Produto> buscarPorCategoria(String categoria) {
        List<Produto> resultado = new ArrayList<>();
        if (categoria == null || categoria.trim().isEmpty()) {
            return resultado;
        }

        String categoriaAlvo = categoria.trim();
        for (Produto produto : listarTodos()) {
            // Comparação case-insensitive - pode ser maiusculo ou minusculo
            if (produto != null
                    && produto.getCategoria() != null
                    && produto.getCategoria().trim().equalsIgnoreCase(categoriaAlvo)) {
                resultado.add(produto);
            }
        }

        return resultado;
    }

    /**
     * Busca produtos cujo nome contenha o trecho informado, ignorando maiúsculas
     * e minúsculas.
     */
    public List<Produto> buscarPorNome(String trecho) {
        List<Produto> resultado = new ArrayList<>();
        if (trecho == null || trecho.trim().isEmpty()) {
            return resultado;
        }
        String termoNormalizado = trecho.trim().toLowerCase();
        for (Produto produto : listarTodos()) {
            // Verifica ocorrência parcial com case- insensitive.
            if (produto != null
                    && produto.getNome() != null
                    && produto.getNome().toLowerCase().contains(termoNormalizado)) {
                resultado.add(produto);
            }
        }

        return resultado;
    }

    /**
     * Valida que o produto não é nulo e possui código valido
     * retornando o código normalizado.
     */
    private String extrairCodigoValido(Produto produto) {
        if (produto == null) {
            throw new IllegalArgumentException("O produto não pode ser nulo.");
        }
        if (produto.getCodigo() == null || produto.getCodigo().trim().isEmpty()) {
            throw new IllegalArgumentException("O código do produto é obrigatório.");
        }
        return produto.getCodigo().trim();
    }

    /**
     * Garante que nenhum campo textual do produto contenha quebras de linha
     * nem o delimitador ponto e virgula
     */
    private void validarTextosParaPersistencia(Produto produto) {
        verificarSemCaracteresProibidos(produto.getCodigo(), "Código");
        if (produto.getCodigo().indexOf('|') >= 0 || produto.getCodigo().indexOf(':') >= 0) {
            throw new IllegalArgumentException(
                    "O campo Código não pode conter os caracteres '|' ou ':'.");
        }
        verificarSemCaracteresProibidos(produto.getNome(), "Nome");
        verificarSemCaracteresProibidos(produto.getDescricao(), "Descrição");
        verificarSemCaracteresProibidos(produto.getCategoria(), "Categoria");

        // Downcasting seguro para validar também o link exclusivo de produtos digitais.
        if (produto instanceof ProdutoDigital digital) {
            verificarSemCaracteresProibidos(digital.getLinkDownload(), "Link de download");
        }
    }

    //Verifica se um texto individual está livre de separador e quebras de linha.
    private void verificarSemCaracteresProibidos(String valor, String nomeCampo) {
        if (valor != null && (valor.indexOf(';') >= 0 || valor.indexOf('\n') >= 0 || valor.indexOf('\r') >= 0)) {
            throw new IllegalArgumentException(
                    "O campo " + nomeCampo + " não pode conter o caractere ';' nem quebras de linha.");
        }
    }
}
