# Regenerates src/test/resources/skillmap/*.json from the Vampirism and Werewolves jars (read only): each configured tree with its nodes' skills inlined.
#   pwsh tools/skillmap-fixtures.ps1 -Mods "C:\...\mods"
param([string]$Mods = "C:\Users\caiom\curseforge\minecraft\Instances\SupernaturalBloodlines\mods")
Add-Type -AssemblyName System.IO.Compression.FileSystem
$out = Join-Path $PSScriptRoot "..\src\test\resources\skillmap"
New-Item -ItemType Directory -Force $out | Out-Null

function Read-Entry($zip, $path) {
    $e = $zip.GetEntry($path)
    if (-not $e) { throw "missing $path" }
    $r = New-Object IO.StreamReader($e.Open()); $t = $r.ReadToEnd(); $r.Close(); return $t | ConvertFrom-Json
}

function Inline($zip, $ns, $cfg) {
    $parts = $cfg.node -split ':'
    $node = Read-Entry $zip ("data/{0}/vampirism/skill_node/{1}.json" -f $parts[0], $parts[1])
    $children = @()
    foreach ($c in @($cfg.children)) { if ($c) { $children += Inline $zip $ns $c } }
    return [ordered]@{ id = $cfg.node; skills = @($node.skills); children = $children }
}

$jobs = @(
    @{ jar = "Vampirism-1.21-1.10.13.jar"; cfg = "data/vampirism/vampirism/configured_skill_tree/{0}.json"; names = "vampire_level", "vampire_lord", "hunter_level", "hunter_lord"; ns = "vampirism" },
    @{ jar = "Werewolves-1.21-2.0.3.4.jar"; cfg = "data/werewolves/vampirism/configured_skill_tree/{0}.json"; names = "werewolf_level", "werewolf_lord"; ns = "werewolves" }
)
foreach ($j in $jobs) {
    $zip = [IO.Compression.ZipFile]::OpenRead((Join-Path $Mods $j.jar))
    foreach ($n in $j.names) {
        $cfg = Read-Entry $zip ($j.cfg -f $n)
        $tree = Inline $zip $j.ns $cfg
        $tree | ConvertTo-Json -Depth 40 | Set-Content (Join-Path $out "$n.json") -Encoding utf8
    }
    $zip.Dispose()
}
