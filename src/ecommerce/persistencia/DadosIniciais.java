package ecommerce.persistencia;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import ecommerce.excecao.PersistenciaException;
import ecommerce.excecao.ProdutoNaoEncontradoException;
import ecommerce.modelo.pagamento.BoletoBancario;
import ecommerce.modelo.pagamento.CartaoCredito;
import ecommerce.modelo.pagamento.Pix;
import ecommerce.modelo.pedido.ItemPedido;
import ecommerce.modelo.pedido.Pedido;
import ecommerce.modelo.pedido.StatusPedido;
import ecommerce.modelo.produto.ProdutoDigital;
import ecommerce.modelo.produto.ProdutoFisico;
import ecommerce.modelo.usuario.Administrador;
import ecommerce.modelo.usuario.Cliente;

/** Gera os dados pré-cadastrados (admin, clientes, produtos, pedidos finalizados) na 1ª execução. */
public class DadosIniciais {

    /**
     * Carrega os três repositórios (usuários e produtos antes de pedidos). Se TODOS estiverem vazios
     * (arquivos inexistentes, ou seja, primeira execução), cria a carga inicial e grava os .txt.
     * Depois desta chamada os repositórios já estão populados: basta o Main chamar este método.
     */
    public static void gerarSeNecessario(RepositorioUsuarios usuarios,
                                         RepositorioProdutos produtos,
                                         RepositorioPedidos pedidos) throws PersistenciaException {
        usuarios.carregar();
        produtos.carregar();
        pedidos.carregar();

        boolean primeiraExecucao = usuarios.listarTodos().isEmpty()
                && produtos.listarTodos().isEmpty()
                && pedidos.listarTodos().isEmpty();
        if (!primeiraExecucao)
            return;

        criarUsuarios(usuarios);
        criarProdutos(produtos);
        criarPedidos(pedidos, usuarios, produtos);

        usuarios.salvar();
        produtos.salvar();
        pedidos.salvar();
    }

    /** Administrador (admin / admin123) e três clientes. */
    private static void criarUsuarios(RepositorioUsuarios usuarios) {
        usuarios.adicionar(new Administrador("admin", "admin123",
                "Administrador da Loja", "admin@loja.com"));

        usuarios.adicionar(new Cliente("maria", "maria123", "Maria Silva", "maria@email.com",
                "123.456.789-09", "Rua das Flores, 120 - Ouro Preto/MG"));
        usuarios.adicionar(new Cliente("joao", "joao123", "João Pereira", "joao@email.com",
                "987.654.321-00", "Avenida Brasil, 450 - Belo Horizonte/MG"));
        usuarios.adicionar(new Cliente("ana", "ana123", "Ana Costa", "ana@email.com",
                "111.222.333-44", "Rua da Paz, 78 - Mariana/MG"));
    }

    /** Seis produtos físicos e quatro digitais. */
    private static void criarProdutos(RepositorioProdutos produtos) {
        // código, nome, descrição, categoria, preço, estoque, peso (kg)
        produtos.adicionar(new ProdutoFisico("F001", "Teclado Mecânico",
                "Teclado mecânico com switches azuis e iluminação RGB", "Informática", 289.90, 15, 0.9));
        produtos.adicionar(new ProdutoFisico("F002", "Mouse Sem Fio",
                "Mouse óptico sem fio de 1600 DPI", "Informática", 59.90, 40, 0.1));
        produtos.adicionar(new ProdutoFisico("F003", "Fone de Ouvido Bluetooth",
                "Fone com cancelamento de ruído e 30 horas de bateria", "Áudio", 199.90, 25, 0.35));
        produtos.adicionar(new ProdutoFisico("F004", "Monitor 24 Polegadas",
                "Monitor Full HD IPS de 75 Hz", "Informática", 749.00, 8, 3.2));
        produtos.adicionar(new ProdutoFisico("F005", "Livro Java: Como Programar",
                "Livro de programação orientada a objetos em Java", "Livros", 129.90, 12, 1.2));
        produtos.adicionar(new ProdutoFisico("F006", "Mochila para Notebook",
                "Mochila impermeável para notebooks de até 15,6 polegadas", "Acessórios", 119.90, 30, 0.8));

        // código, nome, descrição, categoria, preço, tamanho (MB), link
        produtos.adicionar(new ProdutoDigital("D001", "Curso de Java Completo",
                "Curso em vídeo com 40 horas de aulas", "Cursos", 149.90, 2048.0,
                "https://loja.exemplo.com/download/curso-java"));
        produtos.adicionar(new ProdutoDigital("D002", "E-book Estruturas de Dados",
                "E-book com exercícios resolvidos", "E-books", 39.90, 15.5,
                "https://loja.exemplo.com/download/ebook-estruturas"));
        produtos.adicionar(new ProdutoDigital("D003", "Pacote de Ícones",
                "Mais de 500 ícones vetoriais em SVG", "Design", 24.90, 80.0,
                "https://loja.exemplo.com/download/icones"));
        produtos.adicionar(new ProdutoDigital("D004", "Antivírus Licença Anual",
                "Licença de um ano para um dispositivo", "Software", 89.90, 350.0,
                "https://loja.exemplo.com/download/antivirus"));
    }

    /** Seis pedidos em status variados, cobrindo Pix, cartão e boleto. Usa os usuários/produtos já criados. */
    private static void criarPedidos(RepositorioPedidos pedidos, RepositorioUsuarios usuarios,
                                     RepositorioProdutos produtos) throws PersistenciaException {
        try {
            Cliente maria = (Cliente) usuarios.buscarPorLogin("maria");   // DOWNCASTING
            Cliente joao = (Cliente) usuarios.buscarPorLogin("joao");
            Cliente ana = (Cliente) usuarios.buscarPorLogin("ana");

            pedidos.adicionar(new Pedido(pedidos.proximoId(), maria,
                    itens(item(produtos, "F001", 1), item(produtos, "D002", 1)),
                    new Pix(), StatusPedido.ENTREGUE, LocalDateTime.of(2026, 9, 10, 10, 15)));

            pedidos.adicionar(new Pedido(pedidos.proximoId(), joao,
                    itens(item(produtos, "F004", 1)),
                    new CartaoCredito(5), StatusPedido.ENVIADO, LocalDateTime.of(2026, 10, 2, 15, 40)));

            pedidos.adicionar(new Pedido(pedidos.proximoId(), ana,
                    itens(item(produtos, "F005", 2), item(produtos, "F002", 1)),
                    new BoletoBancario(), StatusPedido.AGUARDANDO_PAGAMENTO,
                    LocalDateTime.of(2026, 11, 20, 9, 5)));

            pedidos.adicionar(new Pedido(pedidos.proximoId(), maria,
                    itens(item(produtos, "F003", 1)),
                    new CartaoCredito(2), StatusPedido.CANCELADO, LocalDateTime.of(2026, 10, 18, 18, 22)));

            pedidos.adicionar(new Pedido(pedidos.proximoId(), joao,
                    itens(item(produtos, "D001", 1), item(produtos, "D004", 1)),
                    new Pix(), StatusPedido.PAGO, LocalDateTime.of(2026, 11, 25, 11, 30)));

            pedidos.adicionar(new Pedido(pedidos.proximoId(), ana,
                    itens(item(produtos, "F006", 1), item(produtos, "F002", 2)),
                    new Pix(), StatusPedido.ENTREGUE, LocalDateTime.of(2026, 8, 30, 14, 0)));
        } catch (ProdutoNaoEncontradoException e) {
            throw new PersistenciaException("Dados iniciais inconsistentes: " + e.getMessage());
        }
    }

    private static ItemPedido item(RepositorioProdutos produtos, String codigo, int quantidade)
            throws ProdutoNaoEncontradoException {
        return new ItemPedido(produtos.buscarPorCodigo(codigo), quantidade);
    }

    private static List<ItemPedido> itens(ItemPedido... itens) {
        return Arrays.asList(itens);
    }
}
