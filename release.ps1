# Windows release signing. Keep .signing private and back it up for future updates.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not $env:JAVA_HOME -or -not $env:ANDROID_HOME) { throw 'Set JAVA_HOME and ANDROID_HOME' }
& .\gradlew.bat assembleRelease --console=plain --no-daemon
if ($LASTEXITCODE) { throw 'Gradle failed' }
$signer = Join-Path $env:ANDROID_HOME 'build-tools\35.0.0\apksigner.bat'
$keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
$folder = Join-Path $PSScriptRoot '.signing'
$key = Join-Path $folder 'moe-clock.p12'
$secret = Join-Path $folder 'password.dpapi'
New-Item -Path $folder,dist -ItemType Directory -Force | Out-Null
$apk = 'dist\MoeClock-1.1.0.apk'
try {
    if (!(Test-Path -LiteralPath $key) -and !(Test-Path -LiteralPath $secret)) {
        $bytes = New-Object byte[] 36
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($bytes)
        $rng.Dispose()
        $env:MOE_SIGNING_PASSWORD = [Convert]::ToBase64String($bytes)
        ConvertTo-SecureString $env:MOE_SIGNING_PASSWORD -AsPlainText -Force | ConvertFrom-SecureString |
            Set-Content -LiteralPath $secret -Encoding Ascii
        & $keytool -genkeypair -storetype PKCS12 -keystore $key -alias moe-clock -storepass:env MOE_SIGNING_PASSWORD -keyalg RSA -keysize 3072 -validity 10950 -dname 'CN=Moe Clock'
        if ($LASTEXITCODE) { throw 'Key creation failed' }
    } else {
        if (!(Test-Path -LiteralPath $key) -or !(Test-Path -LiteralPath $secret)) { throw 'Incomplete signing files' }
        $secure = Get-Content -LiteralPath $secret | ConvertTo-SecureString
        $env:MOE_SIGNING_PASSWORD = [Net.NetworkCredential]::new('', $secure).Password
    }
    & $signer -JXmx192m sign --ks $key --ks-pass env:MOE_SIGNING_PASSWORD --out $apk app\build\outputs\apk\release\app-release-unsigned.apk
    if ($LASTEXITCODE) { throw 'Signing failed' }
} finally {
    Remove-Item Env:MOE_SIGNING_PASSWORD -ErrorAction SilentlyContinue
}
& $signer -JXmx192m verify --verbose $apk
if ($LASTEXITCODE) { throw 'Signature verification failed' }
Get-FileHash $apk -Algorithm SHA256
