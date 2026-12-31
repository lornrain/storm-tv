# StormPlane TV 构建脚本（手动 aapt2 链路，不依赖 Gradle）
# 用法：
#   pwsh -File .\build.ps1
#   pwsh -File .\build.ps1 -Sdk "D:\Android\Sdk" -Jdk "D:\jdk17"
#   pwsh -File .\build.ps1 -Keystore ".\my.jks" -KsAlias my -KsPass **** -KeyPass ****
param(
    [string]$Sdk = '',
    [string]$Jdk = '',
    [string]$VersionCode = '3',
    [string]$VersionName = '2.1-tv',
    [string]$Keystore = '',
    [string]$KsAlias = '',
    [string]$KsPass = '',
    [string]$KeyPass = ''
)

$ErrorActionPreference = 'Stop'

$root = $PSScriptRoot
$main = Join-Path $root 'src\main'
$out  = Join-Path $root 'build'

# ---- 探测 Android SDK ----
function Find-Sdk {
    param([string]$hint)
    $cands = @()
    if ($hint) { $cands += $hint }
    if ($env:ANDROID_SDK_ROOT) { $cands += $env:ANDROID_SDK_ROOT }
    if ($env:ANDROID_HOME) { $cands += $env:ANDROID_HOME }
    $cands += 'D:\Android\Sdk'
    if ($env:LOCALAPPDATA) { $cands += (Join-Path $env:LOCALAPPDATA 'Android\Sdk') }
    foreach ($c in $cands) {
        if ($c -and (Test-Path -LiteralPath (Join-Path $c 'build-tools'))) { return (Resolve-Path -LiteralPath $c).Path }
    }
    throw '未找到 Android SDK，请用 -Sdk 指定（需含 build-tools 与 platforms）'
}

# ---- 探测 JDK ----
function Find-Jdk {
    param([string]$hint)
    $cands = @()
    if ($hint) { $cands += $hint }
    if ($env:JAVA_HOME) { $cands += $env:JAVA_HOME }
    $cands += 'D:\jdk17'
    $cands += 'C:\Program Files\Eclipse Adoptium\jdk-17'
    $cands += 'C:\Program Files\Java\jdk-17'
    foreach ($c in $cands) {
        if ($c -and (Test-Path -LiteralPath (Join-Path $c 'bin\javac.exe'))) { return (Resolve-Path -LiteralPath $c).Path }
    }
    throw '未找到 JDK（需要 javac），请用 -Jdk 指定 JDK 17 目录'
}

$sdk = Find-Sdk $Sdk
$jdk = Find-Jdk $Jdk

# build-tools 取版本号最大的一个
$bt = (Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
        Sort-Object { [int]($_.Name -replace '\..*$', '') } -Descending |
        Where-Object { Test-Path (Join-Path $_.FullName 'aapt2.exe') } |
        Select-Object -First 1).FullName
if (-not $bt) { throw 'SDK 里没有可用的 build-tools' }

# platforms 取 android-XX 中最大的一个
$plat = (Get-ChildItem (Join-Path $sdk 'platforms') -Directory |
        Where-Object { $_.Name -like 'android-*' -and (Test-Path (Join-Path $_.FullName 'android.jar')) } |
        Sort-Object { [int]($_.Name -replace 'android-', '') } -Descending |
        Select-Object -First 1).FullName
if (-not $plat) { throw 'SDK 里没有可用的 platforms/android-XX/android.jar' }
$jar = Join-Path $plat 'android.jar'

Write-Host "SDK      : $sdk"
Write-Host "build-tools: $bt"
Write-Host "android.jar: $jar"
Write-Host "JDK      : $jdk"

$env:JAVA_HOME = $jdk
$env:Path = "$jdk\bin;$env:Path"

Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$out\compiled", "$out\gen", "$out\classes", "$out\dex" | Out-Null

Write-Host '[1/6] 编译资源'
& "$bt\aapt2.exe" compile --dir "$main\res" -o "$out\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile 失败' }

Write-Host '[2/6] 链接资源与清单'
& "$bt\aapt2.exe" link -o "$out\base.apk" -I $jar --manifest "$main\AndroidManifest.xml" `
    --java "$out\gen" --min-sdk-version 16 --target-sdk-version 26 `
    --version-code $VersionCode --version-name $VersionName "$out\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link 失败' }

Write-Host '[3/6] 编译 Java'
$rjava = (Get-ChildItem "$out\gen" -Recurse -Filter R.java).FullName
$javaFiles = Get-ChildItem "$main\java" -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
& "$jdk\bin\javac.exe" -source 8 -target 8 -encoding UTF-8 -bootclasspath $jar -classpath $jar `
    -d "$out\classes" $javaFiles $rjava
if ($LASTEXITCODE -ne 0) { throw 'javac 失败' }

Write-Host '[4/6] 转 dex'
& "$bt\d8.bat" --min-api 16 --lib $jar --output "$out\dex" `
    (Get-ChildItem "$out\classes" -Recurse -Filter *.class | Select-Object -ExpandProperty FullName)
if ($LASTEXITCODE -ne 0) { throw 'd8 失败' }

Write-Host '[5/6] 打包 dex 并 zipalign'
Copy-Item "$out\base.apk" "$out\unsigned.apk" -Force
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$out\unsigned.apk", 'Update')
$zip.Entries | Where-Object FullName -eq 'classes.dex' | ForEach-Object { $_.Delete() }
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$out\dex\classes.dex", 'classes.dex', 'Optimal') | Out-Null
$zip.Dispose()
& "$bt\zipalign.exe" -p -f 4 "$out\unsigned.apk" "$out\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'zipalign 失败' }

Write-Host '[6/6] 签名'
if (-not $Keystore) {
    # 没给证书就用本机 debug 证书（仅供自测安装）
    $Keystore = Join-Path $env:USERPROFILE '.android\debug.keystore'
    if (-not $KsAlias) { $KsAlias = 'androiddebugkey' }
    if (-not $KsPass) { $KsPass = 'android' }
    if (-not $KeyPass) { $KeyPass = 'android' }
    if (-not (Test-Path -LiteralPath $Keystore)) { throw '没有 debug 证书，请用 -Keystore 指定签名证书' }
    $apkName = 'stormplane-tv.apk'
} else {
    if (-not $KsAlias) { throw '指定 -Keystore 时必须同时给 -KsAlias' }
    $apkName = 'stormplane-tv-release.apk'
}

& "$bt\apksigner.bat" sign --ks $Keystore --ks-key-alias $KsAlias `
    --ks-pass "pass:$KsPass" --key-pass "pass:$KeyPass" `
    --out "$out\$apkName" "$out\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'apksigner 失败' }

& "$bt\apksigner.bat" verify --print-certs "$out\$apkName"
Write-Host "构建完成: $out\$apkName"
