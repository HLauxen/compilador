# ---------------------------------------------------------------------------
# Script auxiliar: compila o compilador (src -> out) e o executa.
#
# Uso:
#   .\compilador.ps1 [arquivoEntrada] [arquivoSaida]
#
# Exemplos:
#   .\compilador.ps1                                  # entrada.txt -> saida.js
#   .\compilador.ps1 exemplos\entrada.txt saida.js
#
# O script procura o JDK no PATH; se nao achar, tenta usar o JDK que vem
# embutido no Android Studio / IntelliJ (util quando o Java nao esta no PATH).
# ---------------------------------------------------------------------------
param(
    [string]$Entrada = "exemplos\entrada.txt",
    [string]$Saida   = "exemplos\saida.js"
)

$ErrorActionPreference = "Stop"
$raiz = $PSScriptRoot

# Resolve caminhos relativos em relacao a pasta do projeto (e nao ao diretorio atual)
if (-not [System.IO.Path]::IsPathRooted($Entrada)) { $Entrada = Join-Path $raiz $Entrada }
if (-not [System.IO.Path]::IsPathRooted($Saida))   { $Saida   = Join-Path $raiz $Saida }

function Find-Tool($nome) {
    $cmd = Get-Command $nome -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $candidatos = @()
    if ($env:JAVA_HOME) { $candidatos += "$env:JAVA_HOME\bin\$nome.exe" }
    $candidatos += "C:\Program Files\Android\Android Studio\jbr\bin\$nome.exe"
    $jb = Get-ChildItem "C:\Program Files\JetBrains" -Recurse -Filter "$nome.exe" -ErrorAction SilentlyContinue |
          Select-Object -ExpandProperty FullName
    if ($jb) { $candidatos += $jb }

    foreach ($c in $candidatos) {
        if ($c -and (Test-Path $c)) { return $c }
    }
    return $null
}

$javac = Find-Tool "javac"
$java  = Find-Tool "java"

if (-not $javac -or -not $java) {
    Write-Error "Nao encontrei um JDK. Instale o JDK (https://adoptium.net) e tente de novo."
    exit 1
}

$src = Join-Path $raiz "src"
$out = Join-Path $raiz "out"
if (-not (Test-Path $out)) { New-Item -ItemType Directory -Path $out | Out-Null }

Write-Host "Compilando o compilador..." -ForegroundColor Cyan
$arquivos = Get-ChildItem "$src\*.java" | Select-Object -ExpandProperty FullName
& $javac -encoding UTF-8 -d $out $arquivos
if (-not $?) { Write-Error "Falha na compilacao do compilador."; exit 1 }

Write-Host "Executando o compilador: $Entrada -> $Saida`n" -ForegroundColor Cyan
& $java -cp $out Compilador $Entrada $Saida
