# Sistema de E-Commerce em Java

Aplicação desktop em Java Swing (TP2 - BCC 138).

## Requisitos

- **JDK 17 ou superior** (testado com OpenJDK 21), sem dependências externas.
- Ambiente com suporte a interface gráfica (X11/Wayland, Windows ou macOS).

## Compilação

A partir da pasta raiz do projeto:

**Linux / macOS:**
```bash
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name "*.java")
```

**Windows (PowerShell):**
```powershell
New-Item -ItemType Directory -Force -Path bin | Out-Null
$arquivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d bin $arquivos
```

**Windows (CMD):**
```cmd
mkdir bin
dir /s /B src\*.java > fontes.txt
javac -encoding UTF-8 -d bin @fontes.txt
del fontes.txt
```

## Execução

Execute a partir da pasta raiz do projeto (para que o diretório `dados/` seja encontrado e gerado corretamente):

```bash
java -cp bin ecommerce.Main
```

> **Nota (Linux / Wayland ou tiling WMs):** caso a janela abra em branco, execute com:
> ```bash
> _JAVA_AWT_WM_NONREPARENTING=1 java -cp bin ecommerce.Main
> ```

Na primeira execução, os arquivos de dados iniciais (`usuarios.txt`, `produtos.txt` e `pedidos.txt`) são criados automaticamente na pasta `dados/`.

## Credenciais Iniciais

- **Administrador:** `admin` / `admin123`
- **Clientes:**
  - `maria` / `maria123`
  - `joao` / `joao123`
  - `ana` / `ana123`

Novos clientes também podem ser cadastrados pela tela de login em **"Cadastrar-se"**.
