$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force out | Out-Null
Get-ChildItem -LiteralPath out -Recurse -File -Filter *.class | Remove-Item
$files = Get-ChildItem -Path actions,gui,logic,shapes -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 17 -encoding UTF-8 -d out $files
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
