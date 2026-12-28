<#
MatchdaySiu-Android one-command build.
  - prepares a writable Gradle home (sandbox-safe), copying the local Gradle cache when needed
  - runs gradlew with bounded console output (full log at $env:TEMP\matchdaysiu-build.log)
  - prints the APK path, size and SHA-256

Usage (from anywhere):
  pwsh -File scripts\build.ps1                 # Debug (offline)
  pwsh -File scripts\build.ps1 -Mode Release   # Release APK
  pwsh -File scripts\build.ps1 -Mode Both
  pwsh -File scripts\build.ps1 -Online         # allow network (drop --offline)
#>
param(
    [ValidateSet('Debug', 'Release', 'Both')]
    [string]$Mode = 'Debug',
    [switch]$Online
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$srcGradle = Join-Path $env:USERPROFILE '.gradle'

# 1) Writable Gradle home (the sandbox cannot write ~/.gradle)
$gradleHome = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $env:TEMP 'dsh-gradle-home' }
$env:GRADLE_USER_HOME = $gradleHome

function Copy-IfMissing([string]$src, [string]$dst, [string]$label) {
    if (Test-Path $dst) { return }
    if (-not (Test-Path $src)) { Write-Host "WARN: $label cache not found at $src (Gradle may need network)" -ForegroundColor Yellow; return }
    Write-Host "Preparing $label cache (one-time copy, this may take ~1 min)..."
    $parent = Split-Path -Parent $dst
    New-Item -ItemType Directory -Force -Path $parent | Out-Null
    robocopy $src $dst /E /NFL /NDL /NJH /NP /MT:16 | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "robocopy failed for $label (exit $LASTEXITCODE)" }
}
Copy-IfMissing (Join-Path $srcGradle 'wrapper\dists\gradle-8.14.3-bin') (Join-Path $gradleHome 'wrapper\dists\gradle-8.14.3-bin') 'Gradle distribution'
Copy-IfMissing (Join-Path $srcGradle 'caches\modules-2') (Join-Path $gradleHome 'caches\modules-2') 'Gradle modules-2'

# 2) Build
$jobs = @()
if ($Mode -in @('Debug', 'Both')) { $jobs += @{ Task = 'assembleDebug'; Apk = 'app\build\outputs\apk\debug\app-debug.apk' } }
if ($Mode -in @('Release', 'Both')) { $jobs += @{ Task = 'assembleRelease'; Apk = 'app\build\outputs\apk\release\app-release.apk' } }

$gradleArgs = @('--console=plain')
if (-not $Online) { $gradleArgs += '--offline' }

foreach ($job in $jobs) {
    $log = Join-Path $env:TEMP ("matchdaysiu-build-" + $job.Task + ".log")
    Push-Location $root
    try {
        # Native tools write progress to stderr; with ErrorActionPreference=Stop PowerShell
        # would abort on the first stderr line. Judge success by exit code instead.
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        & "$root\gradlew.bat" $job.Task @gradleArgs *> $log
        $code = $LASTEXITCODE
        $ErrorActionPreference = $prevEap
    } finally { Pop-Location }
    if ($code -ne 0) {
        Write-Host "BUILD FAILED: $($job.Task) (exit $code). Last lines:" -ForegroundColor Red
        Get-Content $log -Tail 45
        exit $code
    }
    Get-Content $log -Tail 3
    $apk = Join-Path $root $job.Apk
    if (Test-Path $apk) {
        $item = Get-Item $apk
        $sha = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
        Write-Host "OK $($job.Task): $apk ($($item.Length) bytes)"
        Write-Host "SHA256 $sha"
    } else {
        Write-Host "WARN: build succeeded but APK not found: $apk" -ForegroundColor Yellow
    }
}
