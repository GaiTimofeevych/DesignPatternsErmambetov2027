$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force out | Out-Null
Get-ChildItem -LiteralPath out -Recurse -File -Filter *.class | Remove-Item
$files = Get-ChildItem -Path app,gui,logic,setup,shapes,view -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 17 -encoding UTF-8 -d out $files
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
New-Item -ItemType Directory -Force out/img | Out-Null
Copy-Item -LiteralPath img/logo.png -Destination out/img/logo.png
