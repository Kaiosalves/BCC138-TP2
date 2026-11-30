
package ecommerce.persistencia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ecommerce.excecao.PersistenciaException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.produto.Produto;
import ecommerce.modelo.produto.ProdutoDigital;
import ecommerce.modelo.produto.ProdutoFisico;

/** Guarda os produtos em memória (Map codigo -> Produto) e sincroniza com produtos.txt. */
public class RepositorioProdutos {

    private static final String SEPARADOR = ";";

    private Map<String, Produto> produtos;
    private String caminhoArquivo;

    public RepositorioProdutos(String caminhoArquivo) {
        this.caminhoArquivo = caminhoArquivo;
        this.produtos = new LinkedHashMap<>();
    }

    /**
     * Lê o arquivo e popula o mapa. Se o arquivo ainda não existe, o repositório fica vazio.
     * Se alguma linha estiver inválida, nada é alterado e a exceção informa o número da linha.
     */
    public void carregar() throws PersistenciaException {
        Path caminho = Paths.get(caminhoArquivo);
        if (!Files.exists(caminho)) {
            produtos = new LinkedHashMap<>();
            return;
        }

        List<String> linhas;
        try {
            linhas = Files.readAllLines(caminho, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler '" + caminhoArquivo + "': " + e.getMessage());
        }

        Map<String, Produto> lidos = new LinkedHashMap<>();
        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.trim().isEmpty())
                continue;
            try {
                Produto produto = linhaParaProduto(linha);
                if (lidos.containsKey(produto.getCodigo()))
                    throw new PersistenciaException("código duplicado: " + produto.getCodigo());
                lidos.put(produto.getCodigo(), produto);
            } catch (PersistenciaException e) {
                throw new PersistenciaException(
                        "'" + caminhoArquivo + "', linha " + (i + 1) + ": " + e.getMessage());
            }
        }
        produtos = lidos;
    }

    /** Grava todos os produtos no arquivo (cria a pasta, se necessário). */
    public void salvar() throws PersistenciaException {
        List<String> linhas = new ArrayList<>();
        for (Produto produto : produtos.values()) {
            linhas.add(produto.paraLinhaTexto());   // POLIMORFISMO: cada subclasse define seus atributos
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

    /** @throws IllegalArgumentException se o produto for nulo ou o código já existir. */
    public void adicionar(Produto produto) {
        if (produto == null)
            throw new IllegalArgumentException("Produto não pode ser nulo.");
        if (produtos.containsKey(produto.getCodigo()))
            throw new IllegalArgumentException("Já existe um produto com o código '" + produto.getCodigo() + "'.");
        produtos.put(produto.getCodigo(), produto);
    }

    /** Atualiza um produto já existente no repositório, preservando a ordem de inserção. */
    public void atualizar(Produto produto) throws ProdutoNaoEncontradoException {
        if (produto == null)
            throw new IllegalArgumentException("Produto não pode ser nulo.");
        if (!produtos.containsKey(produto.getCodigo()))
            throw new ProdutoNaoEncontradoException("Produto não encontrado: " + produto.getCodigo());
        produtos.put(produto.getCodigo(), produto);
    }

    public Produto buscarPorCodigo(String codigo) throws ProdutoNaoEncontradoException {
        Produto produto = produtos.get(codigo);
        if (produto == null)
            throw new ProdutoNaoEncontradoException("Produto não encontrado: " + codigo);
        return produto;
    }

    public void remover(String codigo) throws ProdutoNaoEncontradoException {
        if (!produtos.containsKey(codigo))
            throw new ProdutoNaoEncontradoException("Produto não encontrado: " + codigo);
        produtos.remove(codigo);
    }

    public boolean existe(String codigo) {
        return produtos.containsKey(codigo);
    }

    /** @return cópia da lista de produtos (ENCAPSULAMENTO: o mapa interno não é exposto). */
    public List<Produto> listarTodos() {
        return new ArrayList<>(produtos.values());
    }

    /**
     * Converte uma linha do .txt em ProdutoFisico ou ProdutoDigital conforme o campo de tipo.
     * Formato: tipo;codigo;nome;descricao;categoria;preco;estoque;atributos-específicos
     *   FISICO:  ...;peso
     *   DIGITAL: ...;tamanhoMb;link
     */
    private Produto linhaParaProduto(String linha) throws PersistenciaException {
        String[] c = linha.split(SEPARADOR, -1);
        if (c.length < 8)
            throw new PersistenciaException("campos insuficientes (" + c.length + ")");

        String tipo = c[0].trim();
        try {
            String codigo = c[1];
            String nome = c[2];
            String descricao = c[3];
            String categoria = c[4];
            double preco = Double.parseDouble(c[5].trim());
            int estoque = Integer.parseInt(c[6].trim());

            switch (tipo) {
                case "FISICO":
                    if (c.length != 8)
                        throw new PersistenciaException("produto físico deve ter 8 campos, encontrados " + c.length);
                    return new ProdutoFisico(codigo, nome, descricao, categoria, preco, estoque,
                            Double.parseDouble(c[7].trim()));
                case "DIGITAL":
                    if (c.length != 9)
                        throw new PersistenciaException("produto digital deve ter 9 campos, encontrados " + c.length);
                    // o estoque do digital é ilimitado: o valor da coluna é ignorado
                    return new ProdutoDigital(codigo, nome, descricao, categoria, preco,
                            Double.parseDouble(c[7].trim()), c[8]);
                default:
                    throw new PersistenciaException("tipo de produto desconhecido: '" + tipo + "'");
            }
        } catch (IllegalArgumentException e) {
            // inclui NumberFormatException e as validações dos construtores do modelo
            throw new PersistenciaException("dados inválidos: " + e.getMessage());
        }
    }
}
