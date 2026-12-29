param(
    [string]$OutDir = (Join-Path ([IO.Path]::GetTempPath()) 'pvz-compile-check')
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
$progress = Join-Path $root 'progress.txt'
$backup = Join-Path ([IO.Path]::GetTempPath()) ('pvz_progress_test_backup_' + [guid]::NewGuid().ToString('N') + '.txt')
Copy-Item -LiteralPath $progress -Destination $backup -Force

try {
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
    $src = @(Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName })
    $tests = @(Get-ChildItem tests -Filter *.java | ForEach-Object { $_.FullName })
    if ($tests.Count -eq 0) { throw 'No test sources found in tests/' }

    & javac -encoding UTF-8 -cp 'lib/jlayer-1.0.1.jar' -d $OutDir @src
    if ($LASTEXITCODE -ne 0) { throw 'Main source compile failed' }
    & javac -encoding UTF-8 -cp $OutDir -d $OutDir @tests
    if ($LASTEXITCODE -ne 0) { throw 'Test compile failed' }

    $shotDir = Join-Path ([IO.Path]::GetTempPath()) 'pvz_ui_render'
    New-Item -ItemType Directory -Force -Path $shotDir | Out-Null
    $classpath = "$OutDir;lib\jlayer-1.0.1.jar"
    $failed = @()
    foreach ($file in (Get-ChildItem tests -Filter *.java | Sort-Object Name)) {
        $name = [IO.Path]::GetFileNameWithoutExtension($file.Name)
        $javaArgs = @('-Djava.awt.headless=true', '-cp', $classpath, $name)
        if ($name -eq 'UiTestOptionsSound') { $javaArgs += $shotDir }
        $output = & java @javaArgs 2>&1
        if ($LASTEXITCODE -ne 0) {
            Write-Host "FAIL $name (exit $LASTEXITCODE)"
            $output | Write-Host
            $failed += $name
            continue
        }
        Write-Host ("PASS {0}: {1}" -f $name, ($output | Select-Object -Last 1))
    }
    if ($failed.Count -gt 0) {
        throw ("Failed tests: " + ($failed -join ', '))
    }
    Write-Host ("ALL {0} TESTS PASSED" -f $tests.Count)
}
finally {
    Copy-Item -LiteralPath $backup -Destination $progress -Force
    Remove-Item -LiteralPath $backup -Force -ErrorAction SilentlyContinue
    Pop-Location
}
