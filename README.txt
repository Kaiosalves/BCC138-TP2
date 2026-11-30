================================================================================
SISTEMA DE E-COMMERCE EM JAVA (TP2 - BCC 138)
Universidade Federal de Ouro Preto (UFOP) - ICEB / DECOM
Disciplina: Programação Orientada a Objetos (BCC 138)
Professor: Guillermo Cámara-Chávez
================================================================================

1. INTEGRANTES DO GRUPO
-----------------------
- Luiz Henrique Silva Sampaio
- Vinicius Brandao
- Kaio Simoes
- Victor Kangussu Barreto


2. VERSÃO DO JDK UTILIZADA
--------------------------
- OpenJDK 21 (21.0.13)
- Compatível com JDK 17 ou superior (utiliza apenas bibliotecas padrão do Java SE
  e Swing, sem dependências externas).


3. ESTRUTURA DE PASTAS E PACOTES
--------------------------------
.
├── README.txt                      (Este arquivo com instruções)
├── dados/                          (Arquivos .txt de persistência gerados automaticamente)
│   ├── usuarios.txt
│   ├── produtos.txt
│   └── pedidos.txt
└── src/
    └── ecommerce/
        ├── Main.java               (Ponto de entrada da aplicação)
        ├── excecao/                (Exceções personalizadas do domínio)
        ├── modelo/                 (Entidades: Carrinho, Produto, Pagamento, Pedido, Usuario)
        │   ├── produto/            (Produto, ProdutoFisico, ProdutoDigital)
        │   ├── pagamento/          (FormaPagamento, Pix, CartaoCredito, BoletoBancario)
        │   ├── pedido/             (Pedido, ItemPedido, StatusPedido)
        │   └── usuario/            (Usuario, Administrador, Cliente)
        ├── persistencia/           (Repositórios em .txt e carga de DadosIniciais)
        ├── servico/                (Regras de negócio: Autenticacao, Catalogo, Pedido, Relatorio)
        └── gui/                    (Interface gráfica em Java Swing)
            ├── admin/              (TelaAdmin, PainelProdutos, PainelPedidos, PainelRelatorios)
            └── cliente/            (TelaCliente, PainelCatalogo, PainelCarrinho, DialogoPagamento)


4. INSTRUÇÕES DE COMPILAÇÃO
---------------------------
Abra um terminal na pasta raiz do projeto (a mesma pasta que contém "src/" e "README.txt").

Em Linux / macOS:
    mkdir -p bin
    javac -encoding UTF-8 -d bin $(find src -name "*.java")

Em Windows (PowerShell):
    New-Item -ItemType Directory -Force -Path bin | Out-Null
    $arquivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
    javac -encoding UTF-8 -d bin $arquivos

Em Windows (Prompt de Comando / CMD):
    mkdir bin
    dir /s /B src\*.java > fontes.txt
    javac -encoding UTF-8 -d bin @fontes.txt
    del fontes.txt


5. INSTRUÇÕES DE EXECUÇÃO
-------------------------
A partir da pasta raiz do projeto (para que o diretório "dados/" seja encontrado
e preenchido corretamente):

Em Linux / macOS / Windows:
    java -cp bin ecommerce.Main

Na primeira execução, caso os arquivos em "dados/" ainda não existam, o sistema
cria automaticamente os dados iniciais (administrador, clientes, produtos físicos
e digitais e pedidos em diferentes status) em:
    - dados/usuarios.txt
    - dados/produtos.txt
    - dados/pedidos.txt


6. CREDENCIAIS PRÉ-CADASTRADAS (DADOS INICIAIS)
-----------------------------------------------
Perfil Administrador:
    - Login: admin     | Senha: admin123

Perfil Cliente:
    - Login: maria     | Senha: maria123
    - Login: joao      | Senha: joao123
    - Login: ana       | Senha: ana123

Também é possível cadastrar novos clientes diretamente pela tela de login
clicando em "Cadastrar-se".


7. INFORMAÇÕES ADICIONAIS E REQUISITOS DE AMBIENTE
--------------------------------------------------
- Dependências externas: Nenhuma. O projeto utiliza exclusivamente a API padrão
  do Java (Java SE + javax.swing).
- Sistema operacional recomendado: Qualquer sistema com suporte a interface
  gráfica (Linux com X11/Wayland, Windows 10/11 ou macOS) e JDK 17+ instalado.
- Regras de negócio implementadas:
    * Produto físico: estoque limitado, peso em kg, frete de R$ 5,00 + R$ 2,00/kg
      (frete grátis para pedidos com subtotal >= R$ 300,00).
    * Produto digital: estoque ilimitado, tamanho em MB, link de download e frete R$ 0,00.
    * Pix: 5% de desconto sobre o total do pedido (confirmação imediata).
    * Cartão de crédito: até 6x; sem juros em até 3x; a partir da 4ª parcela,
      juros compostos de 2% ao mês sobre as parcelas excedentes (total * 1,02^(parcelas - 3)).
    * Boleto bancário: sem desconto e sem juros; pedido permanece em
      AGUARDANDO_PAGAMENTO até confirmação registrada pelo administrador.
    * Cancelamento: permitido para pedidos em AGUARDANDO_PAGAMENTO ou PAGO,
      restituindo automaticamente o estoque dos produtos físicos.


8. POSSÍVEIS PROBLEMAS E SOLUÇÕES
---------------------------------
- Erro de caracteres acentuados na compilação (Windows):
    Sempre utilize a opção "-encoding UTF-8" no comando javac, conforme indicado
    na seção 4.
- Erro "HeadlessException" ao executar:
    A aplicação usa interface gráfica Swing e precisa ser executada em um ambiente
    com servidor gráfico ativo (desktop).
- Deseja restaurar os dados iniciais do sistema:
    Feche o programa, apague os arquivos .txt dentro da pasta "dados/"
    (usuarios.txt, produtos.txt e pedidos.txt) e execute o programa novamente.
    Os dados pré-cadastrados serão recriados automaticamente.
- Janela Swing abrindo em branco no Linux (Wayland / tiling window managers como Niri, Sway, Hyprland, i3):
    Execute com a variável de ambiente _JAVA_AWT_WM_NONREPARENTING=1:
        _JAVA_AWT_WM_NONREPARENTING=1 java -cp bin ecommerce.Main
- Comando "javac" ou "java" não encontrado:
    Verifique se o JDK (e não apenas o JRE) está instalado e adicionado à variável
    de ambiente PATH (teste com "java -version" e "javac -version").
