# Roda o projeto sem precisar instalar o Maven: baixa uma copia local na primeira vez (pasta .maven).
# Precisa apenas do JDK 17+ instalado e de internet. Uso:  .\rodar.bat   (sobe a aplicacao)  |  .\testar.bat   (roda os testes)
param([string]$meta = 'spring-boot:run')
$ErrorActionPreference = 'Stop'
$versao = '3.9.9'
$pasta = Join-Path $PSScriptRoot '.maven'
$mvn = Join-Path $pasta "apache-maven-$versao\bin\mvn.cmd"

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host 'Java nao encontrado. Instale o JDK 21 e FECHE e ABRA de novo o VS Code/terminal.' -ForegroundColor Red
    exit 1
}

if (-not (Test-Path $mvn)) {
    New-Item -ItemType Directory -Force -Path $pasta | Out-Null
    $zip = Join-Path $pasta 'maven.zip'
    Write-Host "Baixando o Maven $versao (so na primeira vez)..."
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri "https://archive.apache.org/dist/maven/maven-3/$versao/binaries/apache-maven-$versao-bin.zip" -OutFile $zip
    Expand-Archive -Path $zip -DestinationPath $pasta -Force
    Remove-Item $zip
}

Set-Location $PSScriptRoot
& $mvn $meta
