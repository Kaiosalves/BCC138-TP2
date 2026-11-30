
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
import ecommerce.modelo.usuario.Administrador;
import ecommerce.modelo.usuario.Cliente;
import ecommerce.modelo.usuario.Usuario;

/** Guarda os usuários em memória (Map login -> Usuario) e sincroniza com usuarios.txt. */
public class RepositorioUsuarios {

    private static final String SEPARADOR = ";";

    private Map<String, Usuario> usuarios;
    private String caminhoArquivo;

    public RepositorioUsuarios(String caminhoArquivo) {
        this.caminhoArquivo = caminhoArquivo;
        this.usuarios = new LinkedHashMap<>();
    }

    /**
     * Lê o arquivo e popula o mapa. Se o arquivo ainda não existe, o repositório fica vazio.
     * Se alguma linha estiver inválida, nada é alterado e a exceção informa o número da linha.
     */
    public void carregar() throws PersistenciaException {
        Path caminho = Paths.get(caminhoArquivo);
        if (!Files.exists(caminho)) {
            usuarios = new LinkedHashMap<>();
            return;
        }

        List<String> linhas;
        try {
            linhas = Files.readAllLines(caminho, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler '" + caminhoArquivo + "': " + e.getMessage());
        }

        Map<String, Usuario> lidos = new LinkedHashMap<>();
        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.trim().isEmpty())
                continue;
            try {
                Usuario usuario = linhaParaUsuario(linha);
                if (lidos.containsKey(usuario.getLogin()))
                    throw new PersistenciaException("login duplicado: " + usuario.getLogin());
                lidos.put(usuario.getLogin(), usuario);
            } catch (PersistenciaException e) {
                throw new PersistenciaException(
                        "'" + caminhoArquivo + "', linha " + (i + 1) + ": " + e.getMessage());
            }
        }
        usuarios = lidos;
    }

    /** Grava todos os usuários no arquivo (cria a pasta, se necessário). */
    public void salvar() throws PersistenciaException {
        List<String> linhas = new ArrayList<>();
        for (Usuario usuario : usuarios.values()) {
            linhas.add(usuario.paraLinhaTexto());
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

    /** @throws IllegalArgumentException se o usuário for nulo ou o login já existir. */
    public void adicionar(Usuario usuario) {
        if (usuario == null)
            throw new IllegalArgumentException("Usuário não pode ser nulo.");
        if (usuarios.containsKey(usuario.getLogin()))
            throw new IllegalArgumentException("Já existe um usuário com o login '" + usuario.getLogin() + "'.");
        usuarios.put(usuario.getLogin(), usuario);
    }

    /** @return o usuário ou null se não existir. */
    public Usuario buscarPorLogin(String login) {
        return usuarios.get(login);
    }

    public boolean existe(String login) {
        return usuarios.containsKey(login);
    }

    /** @return cópia da lista de usuários (ENCAPSULAMENTO: o mapa interno não é exposto). */
    public List<Usuario> listarTodos() {
        return new ArrayList<>(usuarios.values());
    }

    /** Converte uma linha do .txt em Administrador ou Cliente conforme o campo de perfil. */
    private Usuario linhaParaUsuario(String linha) throws PersistenciaException {
        // -1 mantém o campo final vazio do administrador
        String[] c = linha.split(SEPARADOR, -1);
        if (c.length < 6)
            throw new PersistenciaException("campos insuficientes (" + c.length + ")");

        String perfil = c[0].trim();
        try {
            switch (perfil) {
                case "ADMIN":
                    if (c.length != 6)
                        throw new PersistenciaException("administrador deve ter 6 campos, encontrados " + c.length);
                    return new Administrador(c[1], c[2], c[3], c[4]);
                case "CLIENTE":
                    if (c.length != 7)
                        throw new PersistenciaException("cliente deve ter 7 campos, encontrados " + c.length);
                    return new Cliente(c[1], c[2], c[3], c[4], c[5], c[6]);
                default:
                    throw new PersistenciaException("perfil desconhecido: '" + perfil + "'");
            }
        } catch (IllegalArgumentException e) {
            // os construtores do modelo validam os dados
            throw new PersistenciaException("dados inválidos: " + e.getMessage());
        }
    }
}
