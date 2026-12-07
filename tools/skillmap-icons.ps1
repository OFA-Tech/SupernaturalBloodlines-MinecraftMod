# Regenerates src/test/resources/skillmap/foreign_textures.txt: every skill and action picture the two mods ship (read only), one "<ns>:textures/<dir>/<name>.png" per line.
#   pwsh tools/skillmap-icons.ps1 -Mods "C:\...\mods"
param([string]$Mods = "C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods")
Add-Type -AssemblyName System.IO.Compression.FileSystem
$out = Join-Path $PSScriptRoot "..\src\test\resources\skillmap\foreign_textures.txt"
$lines = @()
foreach ($jar in "Vampirism-1.21-1.10.13.jar", "Werewolves-1.21-2.0.3.4.jar") {
    $zip = [IO.Compression.ZipFile]::OpenRead((Join-Path $Mods $jar))
    foreach ($e in $zip.Entries) {
        if ($e.FullName -match '^assets/([a-z]+)/(textures/(skills|actions)/[a-z0-9_]+\.png)$') { $lines += "$($Matches[1]):$($Matches[2])" }
    }
    $zip.Dispose()
}
$lines | Sort-Object | Set-Content $out -Encoding utf8
"$($lines.Count) pictures"
