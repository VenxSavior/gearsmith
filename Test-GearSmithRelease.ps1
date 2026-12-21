param([string]$Project = (Get-Location).Path)
$ErrorActionPreference = "Stop"
$root = (Resolve-Path -LiteralPath $Project).Path
$issues = [System.Collections.Generic.List[string]]::new()
function Check([bool]$Ok, [string]$Name) {
    if ($Ok) { Write-Host "PASS: $Name" -ForegroundColor Green }
    else { Write-Host "REVIEW: $Name" -ForegroundColor Yellow; $issues.Add($Name) }
}
function Exists([string]$Path) { Test-Path -LiteralPath (Join-Path $root $Path) }
Write-Host "GearSmith release preflight (read-only)"
foreach ($path in @("build.gradle","settings.gradle","gradlew.bat","gradle/wrapper/gradle-wrapper.jar","runelite-plugin.properties","README.md","LICENSE","icon.png","src/main/java/com/gearsmith/GearSmithPlugin.java","src/main/java/com/gearsmith/GearSmithPanel.java","src/main/resources/com/gearsmith/icon.png","src/main/resources/com/gearsmith/equipment.csv")) {
    Check (Exists $path) "$path present"
}
if (Exists "runelite-plugin.properties") {
    $props = @{}
    foreach ($line in Get-Content -LiteralPath (Join-Path $root "runelite-plugin.properties")) {
        if ($line -match '^\s*([^#!=\s]+)\s*=\s*(.*)$') { $props[$Matches[1]] = $Matches[2].Trim() }
    }
    Check ($props["displayName"] -eq "GearSmith") "Display name GearSmith"
    Check ($props["plugins"] -eq "com.gearsmith.GearSmithPlugin") "Plugin class correct"
    Check (-not [string]::IsNullOrWhiteSpace($props["author"]) -and $props["author"] -notmatch 'Your Name|Example|<|TODO') "Author supplied (confirm public identity)"
    Check (-not [string]::IsNullOrWhiteSpace($props["description"])) "Description supplied"
    Check ($props["version"] -eq "0.40.0-beta.1") "Release version matches sidebar"
    Check ($props["build"] -eq "standard") "Standard build requested (review custom Gradle needs before changing)"
}
if (Exists "build.gradle") {
    $b = Get-Content -LiteralPath (Join-Path $root "build.gradle") -Raw
    Check ($b -match 'com\.gearsmith\.GearSmithPluginTest') "Gradle launcher points to GearSmithPluginTest"
    Check ($b -match 'latest\.release') "RuneLite dependency latest.release"
    Check ($b -match 'VERSION_11|JavaLanguageVersion\.of\(11\)|release\s*=\s*11|sourceCompatibility\s*=\s*11|options\.release\.set\(\s*11\s*\)') "Java 11 build target recognizable"
}
if (Exists "settings.gradle") {
    $s = Get-Content -LiteralPath (Join-Path $root "settings.gradle") -Raw
    Check ($s -match 'gearsmith') "Project name GearSmith"
}
if (Exists "LICENSE") {
    Check ((Get-Content -LiteralPath (Join-Path $root "LICENSE") -Raw) -match 'Redistribution and use') "BSD-style license text recognizable; verify copyright"
}
Add-Type -AssemblyName System.Drawing
foreach ($path in @("icon.png","src/main/resources/com/gearsmith/icon.png")) {
    if (Exists $path) {
        $img = [System.Drawing.Image]::FromFile((Join-Path $root $path))
        try { Check ($img.RawFormat.Guid -eq [System.Drawing.Imaging.ImageFormat]::Png.Guid -and $img.Width -le 48 -and $img.Height -le 72) "$path is PNG <=48x72" }
        finally { $img.Dispose() }
    }
}
$src = Join-Path $root "src/main/java"
if (Test-Path -LiteralPath $src) {
    $java = @(Get-ChildItem -LiteralPath $src -Recurse -Filter "*.java")
    $template = @($java | Where-Object { $_.FullName -match '[\\/]com[\\/]example[\\/]|ExamplePlugin|ExampleConfig' })
    Check ($template.Count -eq 0) "No unrenamed template production classes"
    $flags = @($java | Select-String -Pattern 'java\.lang\.reflect|java\.net\.http|HttpURLConnection|ProcessBuilder|Runtime\.getRuntime\(|System\.loadLibrary\(|ObjectInputStream|ObjectOutputStream|Class\.forName\(|java\.awt\.Robot|invokeMenuAction\(')
    Check ($flags.Count -eq 0) "No common restricted API patterns in production Java (heuristic only)"
    foreach ($flag in $flags) { Write-Host ("  Review: " + $flag.Path + ":" + $flag.LineNumber) }
}
Check (-not (Exists "src/main/resources/META-INF/services/net.runelite.client.plugins.Plugin")) "No forbidden plugin service manifest"
if (Get-Command git -ErrorAction SilentlyContinue) {
    $tracked = @(git -C $root ls-files)
    if ($LASTEXITCODE -eq 0) {
        $bad = @($tracked | Where-Object { ($_ -match '(^|/)(\.idea|\.gradle|build|out|\.tmp|\.runelite)(/|$)|\.(class|log|pem|pfx|key|keystore)$|(^|/)(\.env($|\.)|credentials[^/]*|jagex.*\.json$)' -or ($_ -match '\.jar$' -and $_ -ne 'gradle/wrapper/gradle-wrapper.jar')) })
        Check ($bad.Count -eq 0) "No obvious tracked artifact/credential filenames (not a secret-content scan)"
        foreach ($file in $bad) { Write-Host "  Review tracked path: $file" }
    } else { Check $false "Git repository can be inspected" }
} else { Check $false "Git available" }
# Inspect built JAR without executing it. Do not treat an old JAR as proof of a new build.
$libs = Join-Path $root "build/libs"
if (Test-Path -LiteralPath $libs) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $jarOk = $false
    foreach ($jar in Get-ChildItem -LiteralPath $libs -Filter "*.jar") {
        $archive = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName)
        try {
            if ($null -ne $archive.GetEntry("com/gearsmith/GearSmithPlugin.class") -and
                $null -ne $archive.GetEntry("com/gearsmith/equipment.csv") -and
                $null -ne $archive.GetEntry("com/gearsmith/icon.png")) { $jarOk = $true }
        } finally { $archive.Dispose() }
    }
    Check $jarOk "Built JAR contains plugin class, catalog and icon"
} else { Check $false "Build JAR exists; run Gradle clean build first" }
Write-Host ""
Write-Host "$($issues.Count) preflight review item(s). This is not Plugin Hub approval."
Write-Host "Also verify repository visibility, licensing, no secrets in Git history, live gameplay, and CI."
if ($issues.Count -gt 0) { exit 1 }
