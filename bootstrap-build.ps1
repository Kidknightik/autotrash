param(
    [switch]$SkipInit
)

$ErrorActionPreference = 'Stop'

Write-Host 'Stopping old Gradle daemons...'
gradle --stop | Out-Host

if (-not $SkipInit) {
    Write-Host 'Running gradle init (safe mode)...'
    gradle init | Out-Host
}

Write-Host 'Downloading Fabric dependencies...'
gradle downloadFabricDeps --refresh-dependencies --stacktrace | Out-Host

Write-Host 'Building mod...'
gradle build --refresh-dependencies --stacktrace | Out-Host

Write-Host 'Done. Jar should be in build/libs/'
