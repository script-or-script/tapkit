<#
  TAP KIT - build sem Gradle (javac + d8 + aapt2 + zipalign + apksigner)

  Uso:
    ./build.ps1                      APK do gerenciador
    ./build.ps1 -Target <pacote>     APK com taskAffinity daquele alvo

  A chave de assinatura fica FORA da arvore do repositorio (variavel
  TAPKIT_KEYSTORE). Sem ela, o build gera APK nao assinado e avisa - assim um
  clone limpo ainda compila.

  Duas armadilhas de ambiente ja' resolvidas aqui:
    - d8.bat/apksigner.bat expandem "%" no cmd: o build roda num diretorio
      temporario sem "%" no caminho;
    - aapt2 recusa manifesto com BOM: o arquivo e' gravado sem BOM.
#>
param(
    [string]$Target = "",
    [string]$Out = "",
    [string]$Keystore = $env:TAPKIT_KEYSTORE,
    [string]$Alias = "tapkit"
)

$ErrorActionPreference = "Stop"

$S     = if ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT }
         else { "$env:LOCALAPPDATA\Android\Sdk" }

# build-tools e plataforma: pega a maior instalada, nao uma versao fixa
function Maior($pai, $filtro) {
    $p = Join-Path $S $pai
    if (-not (Test-Path $p)) { throw "nao achei $p - instale o SDK do Android" }
    $itens = @(Get-ChildItem $p -Directory | Where-Object { $_.Name -match $filtro })
    if ($itens.Count -eq 0) { throw "nao achei nenhum $pai\* casando $filtro em $p" }
    # ordena por versao numerica, nao por texto (30.0.3 > 9.0.0)
    $itens | Sort-Object { try { [version]($_.Name -replace '[^0-9.]','') } catch { [version]'0.0' } } |
        Select-Object -Last 1
}

$BTdir = Maior "build-tools" '^\d+(\.\d+)+$'
$Plat  = Maior "platforms" '^android-\d+(\.\d+)?$'
$BT    = $BTdir.FullName
$AJAR  = Join-Path $Plat.FullName "android.jar"

# JDK: JAVA_HOME, depois o PATH, depois os diretorios padrao
$JDK = $env:JAVA_HOME
if (-not $JDK -or -not (Test-Path (Join-Path $JDK "bin\javac.exe"))) {
    $javac = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($javac) { $JDK = Split-Path -Parent (Split-Path -Parent $javac.Source) }
}
if (-not $JDK -or -not (Test-Path (Join-Path $JDK "bin\javac.exe"))) {
    $cand = Get-ChildItem "C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
        Where-Object { Test-Path (Join-Path $_.FullName "bin\javac.exe") } |
        Sort-Object Name | Select-Object -Last 1
    if ($cand) { $JDK = $cand.FullName }
}
if (-not $JDK -or -not (Test-Path (Join-Path $JDK "bin\javac.exe"))) {
    throw "nao achei um JDK (17+). Defina JAVA_HOME ou ponha javac no PATH."
}

$AAPT2 = Join-Path $BT "aapt2.exe"
$D8    = Join-Path $BT "d8.bat"
$ZIPAL = Join-Path $BT "zipalign.exe"
$SIGN  = Join-Path $BT "apksigner.bat"

$Raiz = Split-Path -Parent $MyInvocation.MyCommand.Path
$App  = Join-Path $Raiz "app"
if ([string]::IsNullOrWhiteSpace($Out)) { $Out = Join-Path $Raiz "out" }
New-Item -ItemType Directory -Force -Path $Out | Out-Null

$W = Join-Path $env:TEMP "tapkit_build"
if (Test-Path $W) { Remove-Item -Recurse -Force $W }
New-Item -ItemType Directory -Force -Path $W | Out-Null

$afinidade = if ([string]::IsNullOrWhiteSpace($Target)) { "dev.tapkit" } else { $Target }
$nomeApk   = if ([string]::IsNullOrWhiteSpace($Target)) { "tapkit.apk" } else { "tapkit-hijack.apk" }

Write-Host "TAP KIT"
Write-Host "  jdk       : $JDK"
Write-Host "  build-tools: $BT"
Write-Host "  platform  : $AJAR"
Write-Host "  afinidade : $afinidade"
Write-Host "  saida     : $(Join-Path $Out $nomeApk)"

# 1. manifesto com a afinidade escolhida, sem BOM
$manifesto = [System.IO.File]::ReadAllText((Join-Path $App "AndroidManifest.xml"))
$manifesto = $manifesto.Replace("__AFFINITY__", $afinidade)
[System.IO.File]::WriteAllText((Join-Path $W "AndroidManifest.xml"), $manifesto,
    (New-Object System.Text.UTF8Encoding($false)))

# 2. recursos
& $AAPT2 compile --dir (Join-Path $App "res") -o (Join-Path $W "res.zip")
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile falhou" }

$genDir = New-Item -ItemType Directory -Force -Path (Join-Path $W "gen")
& $AAPT2 link -o (Join-Path $W "base-unsigned.apk") `
    -I $AJAR `
    --manifest (Join-Path $W "AndroidManifest.xml") `
    --auto-add-overlay `
    -R (Join-Path $W "res.zip") `
    --java $genDir
if ($LASTEXITCODE -ne 0) { throw "aapt2 link falhou" }

# 3. Java
$classes = New-Item -ItemType Directory -Force -Path (Join-Path $W "classes")
$src = @(Get-ChildItem -Recurse -Filter *.java (Join-Path $App "src") | ForEach-Object { $_.FullName })
$rJava = Join-Path $genDir "dev\tapkit\R.java"
if (Test-Path $rJava) { $src += $rJava }
& "$JDK\bin\javac.exe" --release 17 -classpath $AJAR -d $classes $src
if ($LASTEXITCODE -ne 0) { throw "javac falhou" }

# 4. dex
$dexDir = New-Item -ItemType Directory -Force -Path (Join-Path $W "dex")
$classFiles = @(Get-ChildItem -Recurse -Filter *.class $classes | ForEach-Object { $_.FullName })
if ($classFiles.Count -eq 0) { throw "nenhuma classe compilada" }
& $D8 --lib $AJAR --min-api 21 --output $dexDir $classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 falhou" }

# 5. empacota
Copy-Item (Join-Path $W "base-unsigned.apk") (Join-Path $W "unsigned.apk") -Force
Push-Location (Join-Path $W "dex")
& "$JDK\bin\jar.exe" uf (Join-Path $W "unsigned.apk") classes.dex
Pop-Location
if ($LASTEXITCODE -ne 0) { throw "jar uf falhou" }

& $ZIPAL -f 4 (Join-Path $W "unsigned.apk") (Join-Path $W "aligned.apk")
if ($LASTEXITCODE -ne 0) { throw "zipalign falhou" }

# 6. assina, se houver chave fora da arvore
$saida = Join-Path $Out $nomeApk
if ([string]::IsNullOrWhiteSpace($Keystore) -or -not (Test-Path $Keystore)) {
    Copy-Item (Join-Path $W "aligned.apk") $saida -Force
    Write-Host ""
    Write-Host "AVISO: chave de assinatura nao encontrada (TAPKIT_KEYSTORE)."
    Write-Host "       APK gerado NAO assinado - serve para build local, nao para"
    Write-Host "       distribuir. Veja docs/BUILD.md."
} else {
    & $SIGN sign --ks $Keystore --ks-key-alias $Alias `
        --ks-pass env:TAPKIT_KS_PASS --key-pass env:TAPKIT_KEY_PASS `
        --out $saida (Join-Path $W "aligned.apk")
    if ($LASTEXITCODE -ne 0) { throw "apksigner falhou" }
}
Write-Host "OK $saida"
