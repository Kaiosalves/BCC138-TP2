/* 
Trabalho feito por:
Luiz Henrique Silva Sampaio
Vinicius Brandao
Kaio Simoes
Victor Kangussu Barreto
*/

package ecommerce;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import ecommerce.excecao.PersistenciaException;
import ecommerce.gui.GuiUtils;
import ecommerce.gui.TelaLogin;
import ecommerce.persistencia.DadosIniciais;
import ecommerce.persistencia.RepositorioPedidos;
import ecommerce.persistencia.RepositorioProdutos;
import ecommerce.persistencia.RepositorioUsuarios;
import ecommerce.servico.AutenticacaoService;
import ecommerce.servico.CatalogoService;
import ecommerce.servico.PedidoService;
import ecommerce.servico.RelatorioService;

/** Ponto de entrada: carrega/gera os dados, instancia repositórios e serviços e abre a TelaLogin. */
public class Main {

    private static final String ARQUIVO_USUARIOS = "dados/usuarios.txt";
    private static final String ARQUIVO_PRODUTOS = "dados/produtos.txt";
    private static final String ARQUIVO_PEDIDOS = "dados/pedidos.txt";

    public static void main(String[] args) {
        // Inicia a interface Swing na thread de eventos (EDT)
        SwingUtilities.invokeLater(() -> {
            GuiUtils.aplicarLookAndFeel();

            // Instancia repositórios apontando para os arquivos .txt
            RepositorioUsuarios repoUsuarios = new RepositorioUsuarios(ARQUIVO_USUARIOS);
            RepositorioProdutos repoProdutos = new RepositorioProdutos(ARQUIVO_PRODUTOS);
            RepositorioPedidos repoPedidos = new RepositorioPedidos(ARQUIVO_PEDIDOS, repoUsuarios, repoProdutos);

            // Carrega os dados existentes ou gera os dados iniciais de exemplo
            try {
                DadosIniciais.gerarSeNecessario(repoUsuarios, repoProdutos, repoPedidos);
            } catch (PersistenciaException e) {
                JOptionPane.showMessageDialog(
                        null,
                        "Erro ao carregar ou inicializar os arquivos de dados:\n" + e.getMessage(),
                        "Erro de Inicialização",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Inicializa os serviços e abre a tela de login
            AutenticacaoService autenticacaoService = new AutenticacaoService(repoUsuarios);
            CatalogoService catalogoService = new CatalogoService(repoProdutos, repoPedidos);
            PedidoService pedidoService = new PedidoService(repoPedidos, repoProdutos);
            RelatorioService relatorioService = new RelatorioService(repoPedidos, repoProdutos);

            TelaLogin telaLogin = new TelaLogin(
                    autenticacaoService, catalogoService, pedidoService, relatorioService);
            telaLogin.setVisible(true);
        });
    }
}
